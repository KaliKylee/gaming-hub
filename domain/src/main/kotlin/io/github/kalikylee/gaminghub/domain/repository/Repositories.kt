package io.github.kalikylee.gaminghub.domain.repository

import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.Category
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.GameDraft
import io.github.kalikylee.gaminghub.domain.model.InstalledApp
import io.github.kalikylee.gaminghub.domain.model.Registration
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    /** Todos os jogos da biblioteca, sem ordem garantida. */
    fun observeGames(): Flow<List<Game>>

    /** O jogo com esse id, ou `null` se não existir (ou for excluído). */
    fun observeGame(id: Long): Flow<Game?>

    /** Salva um jogo novo e devolve o id. O rascunho precisa ser válido. */
    suspend fun add(draft: GameDraft, registration: Registration): Long

    suspend fun update(id: Long, draft: GameDraft)

    suspend fun setFavorite(id: Long, favorite: Boolean)

    /** Exclui o jogo e a capa guardada. O histórico de outros jogos não é afetado. */
    suspend fun delete(id: Long)
}

interface CategoryRepository {
    fun observeCategories(): Flow<List<Category>>

    /** Cria a categoria; se já existir uma com o mesmo nome, devolve a existente. */
    suspend fun create(name: String): Long

    /** Remove só a categoria. Os jogos continuam na biblioteca. */
    suspend fun delete(id: Long)
}

interface InstalledAppsRepository {
    /** Apps instalados que têm ícone na tela inicial, em ordem alfabética. */
    suspend fun launchableApps(): List<InstalledApp>
}

interface GameLauncher {
    fun isInstalled(packageName: String): Boolean

    /** Abre o app. `false` se não estiver instalado ou não puder ser aberto. */
    fun launch(packageName: String): Boolean
}

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setAutoUpdateCatalog(enabled: Boolean)

    suspend fun setCatalogChecked(nowMillis: Long)
}
