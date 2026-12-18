package io.github.kalikylee.gaminghub.data.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.kalikylee.gaminghub.domain.classify.CatalogKeyProvider
import io.github.kalikylee.gaminghub.domain.classify.CatalogSignature
import javax.inject.Inject

/**
 * Chave **pública** do catálogo, em `assets/catalog/catalog-public-key.pem`.
 *
 * Ela só serve para conferir assinaturas; quem tem a chave privada (que fica só no celular de
 * quem cuida do catálogo) é quem decide o que o catálogo diz. Sem o arquivo, ou com um arquivo
 * que não seja uma chave EC P-256 válida, a atualização pela internet fica desligada.
 */
class AssetCatalogKeyProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : CatalogKeyProvider {

    private val pem: String? by lazy {
        try {
            context.assets.open("catalog/catalog-public-key.pem").bufferedReader().use { it.readText() }
                .takeIf { CatalogSignature.parsePublicKey(it) != null }
        } catch (e: Exception) {
            null
        }
    }

    override fun publicKeyPem(): String? = pem
}
