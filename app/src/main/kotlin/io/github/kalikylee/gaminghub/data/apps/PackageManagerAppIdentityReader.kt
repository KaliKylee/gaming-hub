package io.github.kalikylee.gaminghub.data.apps

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.kalikylee.gaminghub.domain.classify.AppIdentity
import io.github.kalikylee.gaminghub.domain.classify.AppIdentityReader
import io.github.kalikylee.gaminghub.domain.classify.CertificateFingerprint
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lê do PackageManager o certificado que assinou o app e quem o instalou.
 *
 * Só enxerga apps visíveis ao Gaming Hub (os que têm ícone na tela inicial, por causa do
 * `<queries>` do manifesto). Não pede a permissão de listar todos os apps.
 */
@Singleton
class PackageManagerAppIdentityReader @Inject constructor(
    @ApplicationContext private val context: Context,
) : AppIdentityReader {

    private class Cached(val lastUpdateTime: Long, val identity: AppIdentity)

    // O certificado de um app só muda quando ele é atualizado; assim evitamos reler a cada tela.
    private val cache = ConcurrentHashMap<String, Cached>()

    override suspend fun read(packageName: String): AppIdentity? = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val quick = try {
            pm.getPackageInfoCompat(packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            cache.remove(packageName)
            return@withContext null
        }

        cache[packageName]?.takeIf { it.lastUpdateTime == quick.lastUpdateTime }?.let { return@withContext it.identity }

        val certificates = try {
            certificatesOf(pm, packageName)
        } catch (e: Exception) {
            // Sem certificado legível: o jogo continua sem verificação, nunca com selo falso.
            emptySet()
        }
        val identity = AppIdentity(packageName, certificates, installerOf(pm, packageName))
        cache[packageName] = Cached(quick.lastUpdateTime, identity)
        identity
    }

    private fun certificatesOf(pm: PackageManager, packageName: String): Set<String> {
        val certificates: List<ByteArray> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfoCompat(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            // Os certificados atuais do app, sem o histórico de chaves antigas.
            info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfoCompat(packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.map { it.toByteArray() }.orEmpty()
        }
        return certificates.map(CertificateFingerprint::ofCertificate).toSet()
    }

    private fun installerOf(pm: PackageManager, packageName: String): String? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.getInstallSourceInfo(packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(packageName)
        }
    } catch (e: Exception) {
        null
    }

    private fun PackageManager.getPackageInfoCompat(packageName: String, flags: Int): PackageInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            getPackageInfo(packageName, flags)
        }
}
