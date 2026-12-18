package io.github.kalikylee.gaminghub.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.kalikylee.gaminghub.domain.model.InstalledApp
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import io.github.kalikylee.gaminghub.domain.repository.InstalledAppsRepository
import io.github.kalikylee.gaminghub.domain.usecase.AddGamesFromInstalledApps
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InstalledAppsUiState(
    val loading: Boolean = true,
    val apps: List<InstalledApp> = emptyList(),
    /** Pacotes que já são jogos da biblioteca. */
    val inLibrary: Set<String> = emptySet(),
    val selected: Set<String> = emptySet(),
    val adding: Boolean = false,
)

@HiltViewModel
class InstalledAppsViewModel @Inject constructor(
    private val installedApps: InstalledAppsRepository,
    private val games: GameRepository,
    private val addGames: AddGamesFromInstalledApps,
) : ViewModel() {

    private val _state = MutableStateFlow(InstalledAppsUiState())
    val state: StateFlow<InstalledAppsUiState> = _state.asStateFlow()

    private val _done = Channel<Unit>(Channel.BUFFERED)

    /** Emite quando os jogos foram adicionados e a tela deve fechar. */
    val done: Flow<Unit> = _done.receiveAsFlow()

    init {
        viewModelScope.launch {
            val apps = installedApps.launchableApps()
            val existing = games.observeGames().first().mapNotNull { it.packageName }.toSet()
            _state.update { it.copy(loading = false, apps = apps, inLibrary = existing) }
        }
    }

    fun toggle(packageName: String) = _state.update {
        if (packageName in it.inLibrary) it
        else it.copy(selected = if (packageName in it.selected) it.selected - packageName else it.selected + packageName)
    }

    fun confirm() {
        val current = _state.value
        if (current.adding || current.selected.isEmpty()) return
        _state.update { it.copy(adding = true) }
        viewModelScope.launch {
            try {
                addGames(current.apps.filter { it.packageName in current.selected })
                _done.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(adding = false) }
            }
        }
    }
}
