package io.github.kalikylee.gaminghub.data.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.kalikylee.gaminghub.domain.classify.CatalogJson
import io.github.kalikylee.gaminghub.domain.classify.CatalogRepository
import io.github.kalikylee.gaminghub.domain.classify.PortCatalog
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Catálogo de ports que vai dentro do próprio APK (`assets/catalog/catalog.json`).
 *
 * Por estar dentro do APK, ele é protegido pela mesma assinatura do app: ninguém
 * consegue trocar o catálogo sem refazer (e reassinar) o app. Não usa internet.
 */
@Singleton
class AssetCatalogRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : CatalogRepository {

    private val mutex = Mutex()

    @Volatile
    private var cached: PortCatalog? = null

    override suspend fun load(): PortCatalog {
        cached?.let { return it }
        return mutex.withLock {
            cached ?: withContext(Dispatchers.IO) { read() }.also { cached = it }
        }
    }

    private fun read(): PortCatalog {
        val text = try {
            context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            return PortCatalog.withProblems(listOf("Não consegui abrir o arquivo do catálogo."))
        }
        return CatalogJson.parse(text)
    }

    private companion object {
        const val ASSET_PATH = "catalog/catalog.json"
    }
}
