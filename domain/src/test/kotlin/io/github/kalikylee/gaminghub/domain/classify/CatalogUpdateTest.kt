package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import io.github.kalikylee.gaminghub.domain.repository.SettingsRepository
import java.io.IOException
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Analisador de mentira: "v=3" vira um catálogo de versão 3; qualquer outra coisa é ilegível. */
private object FakeParser : CatalogParser {
    override fun parse(text: String): PortCatalog {
        val version = Regex("^v=(\\d+)$").find(text.trim())?.groupValues?.get(1)?.toInt()
            ?: return PortCatalog.unreadable(listOf("ilegível"))
        return PortCatalog.of(emptyList(), emptyList(), version)
    }
}

private class FakeSettings(var value: AppSettings = AppSettings()) : SettingsRepository {
    private val state = MutableStateFlow(value)
    override val settings = state
    override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
    override suspend fun setDynamicColor(enabled: Boolean) { state.value = state.value.copy(useDynamicColor = enabled) }
    override suspend fun setAutoUpdateCatalog(enabled: Boolean) { state.value = state.value.copy(autoUpdateCatalog = enabled) }
    override suspend fun setCatalogChecked(nowMillis: Long) { state.value = state.value.copy(lastCatalogCheckMillis = nowMillis) }
}

private class FakeStore(var stored: StoredCatalog? = null) : RemoteCatalogStore {
    var writes = 0
    override suspend fun read() = stored
    override suspend fun write(files: CatalogFiles, downloadedAtMillis: Long) {
        writes++
        stored = StoredCatalog(files, downloadedAtMillis)
    }
}

private class FakeBundled(var text: String? = "v=1") : BundledCatalogSource {
    override suspend fun readText() = text
}

private class FakeKeys(var pem: String?) : CatalogKeyProvider {
    override fun publicKeyPem() = pem
}

private class FakeDownloader(var next: () -> CatalogFiles) : CatalogDownloader {
    var calls = 0
    override suspend fun download(): CatalogFiles {
        calls++
        return next()
    }
}

class CatalogUpdateTest {

    private val pair = KeyPairGenerator.getInstance("EC")
        .apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
    private val pem = "-----BEGIN PUBLIC KEY-----\n" + Base64.getEncoder().encodeToString(pair.public.encoded) +
        "\n-----END PUBLIC KEY-----"

    private fun sign(content: ByteArray, key: java.security.PrivateKey = pair.private): String =
        Base64.getEncoder().encodeToString(
            Signature.getInstance("SHA256withECDSA").run { initSign(key); update(content); sign() },
        )

    private fun signed(text: String) = text.toByteArray().let { CatalogFiles(it, sign(it)) }

    private class Env(
        val bundled: FakeBundled,
        val store: FakeStore,
        val keys: FakeKeys,
        val downloader: FakeDownloader,
        val settings: FakeSettings,
        val repository: LayeredCatalogRepository,
        val update: UpdateCatalog,
    )

    private fun env(
        bundledText: String? = "v=1",
        stored: StoredCatalog? = null,
        keyPem: String? = pem,
        download: () -> CatalogFiles = { signed("v=2") },
    ): Env {
        val bundled = FakeBundled(bundledText)
        val store = FakeStore(stored)
        val keys = FakeKeys(keyPem)
        val downloader = FakeDownloader(download)
        val settings = FakeSettings()
        val repository = LayeredCatalogRepository(bundled, store, keys, FakeParser)
        return Env(bundled, store, keys, downloader, settings, repository,
            UpdateCatalog(downloader, store, keys, repository, FakeParser, settings))
    }

    // ---------- escolha entre o catálogo do APK e o baixado

    @Test
    fun `sem catalogo baixado vale o do apk`() = runBlocking {
        val status = env().repository.status()

        assertEquals(CatalogSource.BUNDLED, status.source)
        assertEquals(1, status.catalog.version)
        assertNull(status.downloadedAtMillis)
    }

    @Test
    fun `catalogo baixado com versao maior e assinatura valida vence`() = runBlocking {
        val e = env(stored = StoredCatalog(signed("v=5"), 1234L))

        val status = e.repository.status()

        assertEquals(CatalogSource.DOWNLOADED, status.source)
        assertEquals(5, status.catalog.version)
        assertEquals(1234L, status.downloadedAtMillis)
    }

    @Test
    fun `catalogo baixado com versao igual ou menor perde para o do apk`() = runBlocking {
        assertEquals(CatalogSource.BUNDLED, env(bundledText = "v=5", stored = StoredCatalog(signed("v=5"), 1L)).repository.status().source)
        assertEquals(CatalogSource.BUNDLED, env(bundledText = "v=5", stored = StoredCatalog(signed("v=4"), 1L)).repository.status().source)
    }

    @Test
    fun `arquivo baixado e trocado no aparelho e ignorado`() = runBlocking {
        val stranger = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val content = "v=9".toByteArray()
        val forged = StoredCatalog(CatalogFiles(content, sign(content, stranger.private)), 1L)

        val status = env(stored = forged).repository.status()

        assertEquals(CatalogSource.BUNDLED, status.source)
        assertEquals(1, status.catalog.version)
        assertTrue(status.catalog.problems.any { it.contains("assinatura") })
    }

    @Test
    fun `sem chave configurada o catalogo baixado nao e usado`() = runBlocking {
        val status = env(keyPem = null, stored = StoredCatalog(signed("v=7"), 1L)).repository.status()

        assertEquals(CatalogSource.BUNDLED, status.source)
    }

    @Test
    fun `catalogo do apk ilegivel resulta em catalogo vazio com aviso`() = runBlocking {
        val status = env(bundledText = null).repository.status()

        assertTrue(status.catalog.isEmpty)
        assertTrue(status.catalog.problems.isNotEmpty())
    }

    // ---------- atualização

    @Test
    fun `atualizacao valida grava, recarrega e avisa as telas`() = runBlocking {
        val e = env()
        val before = e.repository.revision.value

        val result = e.update(nowMillis = 1000L)

        assertEquals(UpdateResult.Updated(version = 2, entries = 0), result)
        assertEquals(1, e.store.writes)
        assertEquals(2, e.repository.status().catalog.version)
        assertEquals(CatalogSource.DOWNLOADED, e.repository.status().source)
        assertTrue(e.repository.revision.value > before)
        assertEquals(1000L, e.settings.settings.first().lastCatalogCheckMillis)
    }

    @Test
    fun `assinatura invalida nao grava nada`() = runBlocking {
        val stranger = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val content = "v=2".toByteArray()
        val e = env(download = { CatalogFiles(content, sign(content, stranger.private)) })

        val result = e.update(nowMillis = 1L)

        assertEquals(UpdateResult.Failed(UpdateFailure.BAD_SIGNATURE), result)
        assertEquals(0, e.store.writes)
        assertEquals(1, e.repository.status().catalog.version)
    }

    @Test
    fun `conteudo alterado depois de assinado e recusado`() = runBlocking {
        val good = signed("v=2")
        val e = env(download = { CatalogFiles("v=3".toByteArray(), good.signature) })

        assertEquals(UpdateResult.Failed(UpdateFailure.BAD_SIGNATURE), e.update(nowMillis = 1L))
    }

    @Test
    fun `versao mais antiga que a em uso e recusada mesmo com assinatura valida`() = runBlocking {
        val e = env(bundledText = "v=5", download = { signed("v=3") })

        assertEquals(UpdateResult.Failed(UpdateFailure.OLDER_VERSION), e.update(nowMillis = 1L))
        assertEquals(0, e.store.writes)
    }

    @Test
    fun `mesma versao nao grava de novo`() = runBlocking {
        val e = env(bundledText = "v=2", download = { signed("v=2") })

        assertEquals(UpdateResult.AlreadyUpToDate(2), e.update(nowMillis = 1L))
        assertEquals(0, e.store.writes)
    }

    @Test
    fun `catalogo assinado mas ilegivel e recusado`() = runBlocking {
        val e = env(download = { signed("isto nao e um catalogo") })

        assertEquals(UpdateResult.Failed(UpdateFailure.UNREADABLE_CATALOG), e.update(nowMillis = 1L))
    }

    @Test
    fun `sem chave nem tenta baixar`() = runBlocking {
        val e = env(keyPem = null)

        assertEquals(UpdateResult.Failed(UpdateFailure.NO_KEY), e.update(nowMillis = 1L))
        assertEquals(0, e.downloader.calls)
    }

    @Test
    fun `falha de rede nao conta como verificacao feita`() = runBlocking {
        val e = env(download = { throw IOException("sem rede") })

        assertEquals(UpdateResult.Failed(UpdateFailure.DOWNLOAD_FAILED), e.update(nowMillis = 99L))
        assertEquals(0L, e.settings.settings.first().lastCatalogCheckMillis)
    }

    // ---------- automático

    @Test
    fun `automatico desligado nunca baixa`() = runBlocking {
        val e = env()

        assertNull(AutoUpdateCatalog(e.settings, e.update).runIfDue(nowMillis = Long.MAX_VALUE / 2))
        assertEquals(0, e.downloader.calls)
    }

    @Test
    fun `automatico respeita o intervalo de um dia`() = runBlocking {
        val e = env()
        e.settings.setAutoUpdateCatalog(true)
        val auto = AutoUpdateCatalog(e.settings, e.update)
        val day = AutoUpdateCatalog.MIN_INTERVAL_MILLIS

        assertTrue(auto.runIfDue(nowMillis = day * 10) is UpdateResult.Updated)
        assertNull(auto.runIfDue(nowMillis = day * 10 + day - 1))
        assertEquals(1, e.downloader.calls)
        // Já passou um dia: confere de novo (e não há novidade).
        assertEquals(UpdateResult.AlreadyUpToDate(2), auto.runIfDue(nowMillis = day * 11 + 1))
    }

    @Test
    fun `automatico sem rede tenta de novo na proxima abertura`() = runBlocking {
        val e = env(download = { throw IOException("sem rede") })
        e.settings.setAutoUpdateCatalog(true)
        val auto = AutoUpdateCatalog(e.settings, e.update)

        auto.runIfDue(nowMillis = AutoUpdateCatalog.MIN_INTERVAL_MILLIS * 5)
        auto.runIfDue(nowMillis = AutoUpdateCatalog.MIN_INTERVAL_MILLIS * 5 + 1)

        assertEquals(2, e.downloader.calls)
    }
}
