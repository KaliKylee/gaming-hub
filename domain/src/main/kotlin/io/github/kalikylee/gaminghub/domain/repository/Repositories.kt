package io.github.kalikylee.gaminghub.domain.repository

import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    /** Todos os jogos da biblioteca, em ordem alfabética. */
    fun observeGames(): Flow<List<Game>>
}

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)
}
