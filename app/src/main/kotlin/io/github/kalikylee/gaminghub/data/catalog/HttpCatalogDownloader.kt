package io.github.kalikylee.gaminghub.data.catalog

import io.github.kalikylee.gaminghub.BuildConfig
import io.github.kalikylee.gaminghub.domain.classify.CatalogDownloader
import io.github.kalikylee.gaminghub.domain.classify.CatalogFiles
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Baixa `catalog.json` e `catalog.json.sig` por HTTPS.
 *
 * O download é só um GET de dois arquivos públicos: não envia nenhum dado da biblioteca, de
 * conta ou do aparelho (o servidor enxerga apenas o endereço de internet, como em qualquer
 * site). O conteúdo só é lido depois que a assinatura for conferida, e o tamanho é limitado.
 */
class HttpCatalogDownloader @Inject constructor() : CatalogDownloader {

    override suspend fun download(): CatalogFiles = withContext(Dispatchers.IO) {
        val base = BuildConfig.CATALOG_BASE_URL
        if (!base.startsWith("https://")) throw IOException("o endereço do catálogo precisa ser https")
        val content = fetch("$base/catalog.json", MAX_CATALOG_BYTES)
        val signature = fetch("$base/catalog.json.sig", MAX_SIGNATURE_BYTES).decodeToString()
        CatalogFiles(content, signature)
    }

    private fun fetch(address: String, maxBytes: Int): ByteArray {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.useCaches = false
            connection.setRequestProperty("User-Agent", "GamingHub/${BuildConfig.VERSION_NAME}")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("resposta ${connection.responseCode}")
            }
            return connection.inputStream.use { it.readLimited(maxBytes) }
        } finally {
            connection.disconnect()
        }
    }

    private fun InputStream.readLimited(maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            if (out.size() + read > maxBytes) throw IOException("arquivo maior que o permitido")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 15_000
        const val MAX_CATALOG_BYTES = 512 * 1024
        const val MAX_SIGNATURE_BYTES = 1024
    }
}
