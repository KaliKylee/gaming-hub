package io.github.kalikylee.gaminghub.data.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.kalikylee.gaminghub.domain.classify.BundledCatalogSource
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Catálogo que vai dentro do APK (`assets/catalog/catalog.json`).
 *
 * Por estar dentro do APK, ele é protegido pela mesma assinatura do app: ninguém troca o
 * catálogo sem refazer (e reassinar) o app.
 */
class AssetBundledCatalogSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : BundledCatalogSource {

    override suspend fun readText(): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/catalog.json").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        }
    }
}
