package io.github.kalikylee.gaminghub.data.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.kalikylee.gaminghub.domain.classify.CatalogFiles
import io.github.kalikylee.gaminghub.domain.classify.RemoteCatalogStore
import io.github.kalikylee.gaminghub.domain.classify.StoredCatalog
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Guarda o último catálogo baixado no armazenamento privado do app (`files/catalog-remote/`).
 *
 * O conteúdo guardado **não é confiado por estar ali**: a assinatura é conferida de novo a
 * cada leitura (veja `LayeredCatalogRepository`).
 */
class FileRemoteCatalogStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : RemoteCatalogStore {

    private val dir get() = File(context.filesDir, "catalog-remote")

    override suspend fun read(): StoredCatalog? = withContext(Dispatchers.IO) {
        try {
            val content = File(dir, CONTENT).takeIf { it.isFile }?.readBytes() ?: return@withContext null
            val signature = File(dir, SIGNATURE).takeIf { it.isFile }?.readText() ?: return@withContext null
            val at = File(dir, DOWNLOADED_AT).takeIf { it.isFile }?.readText()?.trim()?.toLongOrNull() ?: 0L
            StoredCatalog(CatalogFiles(content, signature), at)
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun write(files: CatalogFiles, downloadedAtMillis: Long) {
        withContext(Dispatchers.IO) {
            dir.mkdirs()
            // Escreve em arquivos temporários e só então troca: uma queda no meio não deixa
            // um arquivo pela metade. Se ficar misturado, a assinatura não confere e é ignorado.
            val tmpContent = File(dir, "$CONTENT.tmp").apply { writeBytes(files.content) }
            val tmpSignature = File(dir, "$SIGNATURE.tmp").apply { writeText(files.signature) }
            val tmpAt = File(dir, "$DOWNLOADED_AT.tmp").apply { writeText(downloadedAtMillis.toString()) }
            check(tmpContent.renameTo(File(dir, CONTENT))) { "não consegui guardar o catálogo" }
            check(tmpSignature.renameTo(File(dir, SIGNATURE))) { "não consegui guardar a assinatura" }
            check(tmpAt.renameTo(File(dir, DOWNLOADED_AT))) { "não consegui guardar a data" }
        }
    }

    private companion object {
        const val CONTENT = "catalog.json"
        const val SIGNATURE = "catalog.json.sig"
        const val DOWNLOADED_AT = "downloaded_at"
    }
}
