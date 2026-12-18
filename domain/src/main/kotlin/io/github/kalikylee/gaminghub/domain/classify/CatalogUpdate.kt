package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.repository.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Transforma o texto do `catalog.json` em um [PortCatalog]. */
interface CatalogParser {
    fun parse(text: String): PortCatalog
}

/** O catálogo que vai dentro do APK. */
interface BundledCatalogSource {
    /** `null` se o arquivo não puder ser aberto. */
    suspend fun readText(): String?
}

/** A chave pública que confere as assinaturas. Fica no app; a chave privada não. */
interface CatalogKeyProvider {
    /** `null` se a chave ainda não foi configurada neste app. */
    fun publicKeyPem(): String?
}

/** Os dois arquivos publicados: o catálogo e a assinatura dele. */
class CatalogFiles(val content: ByteArray, val signature: String)

/** Catálogo baixado que o app guardou no aparelho. */
class StoredCatalog(val files: CatalogFiles, val downloadedAtMillis: Long)

interface CatalogDownloader {
    /** Baixa o catálogo e a assinatura. Lança [IOException] se falhar. */
    suspend fun download(): CatalogFiles
}

interface RemoteCatalogStore {
    suspend fun read(): StoredCatalog?
    suspend fun write(files: CatalogFiles, downloadedAtMillis: Long)
}

enum class CatalogSource { BUNDLED, DOWNLOADED }

data class CatalogStatus(
    val catalog: PortCatalog,
    val source: CatalogSource,
    val downloadedAtMillis: Long?,
)

/**
 * Escolhe o catálogo em uso: o que vem no APK ou o baixado, o que tiver **versão maior**.
 *
 * O catálogo baixado só conta se a assinatura for válida **de novo, a cada leitura**; assim
 * um arquivo trocado no armazenamento do app é ignorado. Em empate vale o do APK.
 */
@Singleton
class LayeredCatalogRepository @Inject constructor(
    private val bundled: BundledCatalogSource,
    private val store: RemoteCatalogStore,
    private val keys: CatalogKeyProvider,
    private val parser: CatalogParser,
) : CatalogRepository {

    private val mutex = Mutex()
    private var cached: CatalogStatus? = null
    private val _revision = MutableStateFlow(0)

    override val revision: StateFlow<Int> = _revision.asStateFlow()

    override suspend fun load(): PortCatalog = status().catalog

    override suspend fun status(): CatalogStatus = mutex.withLock {
        cached ?: compute().also { cached = it }
    }

    override suspend fun reload() {
        mutex.withLock { cached = null }
        _revision.value += 1
    }

    private suspend fun compute(): CatalogStatus {
        val embedded = bundled.readText()?.let(parser::parse)
            ?: PortCatalog.unreadable(listOf("Não consegui abrir o catálogo que vem dentro do app."))

        val stored = store.read() ?: return CatalogStatus(embedded, CatalogSource.BUNDLED, null)
        val pem = keys.publicKeyPem()
        val trusted = pem != null && CatalogSignature.isValid(stored.files.content, stored.files.signature, pem)
        if (!trusted) {
            val note = "O catálogo baixado foi ignorado: a assinatura não confere."
            return CatalogStatus(embedded.plusProblems(listOf(note)), CatalogSource.BUNDLED, null)
        }
        val downloaded = parser.parse(stored.files.content.decodeToString())
        return if (downloaded.isReadable && downloaded.version > embedded.version) {
            CatalogStatus(downloaded, CatalogSource.DOWNLOADED, stored.downloadedAtMillis)
        } else {
            CatalogStatus(embedded, CatalogSource.BUNDLED, null)
        }
    }
}

enum class UpdateFailure { NO_KEY, ALREADY_RUNNING, DOWNLOAD_FAILED, BAD_SIGNATURE, UNREADABLE_CATALOG, OLDER_VERSION }

sealed interface UpdateResult {
    data class Updated(val version: Int, val entries: Int) : UpdateResult
    data class AlreadyUpToDate(val version: Int) : UpdateResult
    data class Failed(val reason: UpdateFailure) : UpdateResult
}

/**
 * Baixa o catálogo publicado e só o aceita se:
 *
 * 1. a assinatura bater com a chave pública do app (antes de ler qualquer conteúdo);
 * 2. o arquivo for legível; e
 * 3. a versão **não for menor** que a do catálogo em uso (contra cópias antigas).
 */
@Singleton
class UpdateCatalog @Inject constructor(
    private val downloader: CatalogDownloader,
    private val store: RemoteCatalogStore,
    private val keys: CatalogKeyProvider,
    private val repository: CatalogRepository,
    private val parser: CatalogParser,
    private val settings: SettingsRepository,
) {
    private val running = Mutex()

    suspend operator fun invoke(nowMillis: Long = System.currentTimeMillis()): UpdateResult {
        // Dois pedidos ao mesmo tempo (botão + automático) viram um só.
        if (!running.tryLock()) return UpdateResult.Failed(UpdateFailure.ALREADY_RUNNING)
        try {
            val result = run(nowMillis)
            // Sem rede não conta como verificação feita: tentamos de novo na próxima abertura.
            if (result != UpdateResult.Failed(UpdateFailure.DOWNLOAD_FAILED)) settings.setCatalogChecked(nowMillis)
            return result
        } finally {
            running.unlock()
        }
    }

    private suspend fun run(nowMillis: Long): UpdateResult {
        val pem = keys.publicKeyPem() ?: return UpdateResult.Failed(UpdateFailure.NO_KEY)
        val files = try {
            downloader.download()
        } catch (e: IOException) {
            return UpdateResult.Failed(UpdateFailure.DOWNLOAD_FAILED)
        }
        if (!CatalogSignature.isValid(files.content, files.signature, pem)) {
            return UpdateResult.Failed(UpdateFailure.BAD_SIGNATURE)
        }
        val incoming = parser.parse(files.content.decodeToString())
        if (!incoming.isReadable) return UpdateResult.Failed(UpdateFailure.UNREADABLE_CATALOG)

        val inUse = repository.status().catalog.version
        return when {
            incoming.version < inUse -> UpdateResult.Failed(UpdateFailure.OLDER_VERSION)
            incoming.version == inUse -> UpdateResult.AlreadyUpToDate(inUse)
            else -> {
                store.write(files, nowMillis)
                repository.reload()
                UpdateResult.Updated(incoming.version, incoming.size)
            }
        }
    }
}

/** Atualiza sozinho, no máximo uma vez por dia, e só se a pessoa ligou essa opção. */
class AutoUpdateCatalog @Inject constructor(
    private val settings: SettingsRepository,
    private val update: UpdateCatalog,
) {
    /** `null` se não era hora (ou a opção está desligada). */
    suspend fun runIfDue(nowMillis: Long = System.currentTimeMillis()): UpdateResult? {
        val current = settings.settings.first()
        if (!current.autoUpdateCatalog) return null
        if (nowMillis - current.lastCatalogCheckMillis < MIN_INTERVAL_MILLIS) return null
        return update(nowMillis)
    }

    companion object {
        const val MIN_INTERVAL_MILLIS = 24L * 60 * 60 * 1000
    }
}
