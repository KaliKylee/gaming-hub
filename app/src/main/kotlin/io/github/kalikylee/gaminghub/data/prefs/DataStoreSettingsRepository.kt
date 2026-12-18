package io.github.kalikylee.gaminghub.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import io.github.kalikylee.gaminghub.domain.repository.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            // Falha de leitura do arquivo: usa os padrões em vez de fechar o app.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == preferences[THEME_MODE] }
                    ?: ThemeMode.DARK,
                useDynamicColor = preferences[DYNAMIC_COLOR] ?: false,
                autoUpdateCatalog = preferences[AUTO_UPDATE_CATALOG] ?: false,
                lastCatalogCheckMillis = preferences[LAST_CATALOG_CHECK] ?: 0L,
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setAutoUpdateCatalog(enabled: Boolean) {
        dataStore.edit { it[AUTO_UPDATE_CATALOG] = enabled }
    }

    override suspend fun setCatalogChecked(nowMillis: Long) {
        dataStore.edit { it[LAST_CATALOG_CHECK] = nowMillis }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val AUTO_UPDATE_CATALOG = booleanPreferencesKey("auto_update_catalog")
        val LAST_CATALOG_CHECK = longPreferencesKey("last_catalog_check")
    }
}
