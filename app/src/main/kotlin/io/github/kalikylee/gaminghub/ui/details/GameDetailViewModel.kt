package io.github.kalikylee.gaminghub.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.kalikylee.gaminghub.domain.classify.CatalogRepository
import io.github.kalikylee.gaminghub.domain.classify.GameVerifier
import io.github.kalikylee.gaminghub.domain.classify.Provenance
import io.github.kalikylee.gaminghub.domain.model.Category
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.repository.CategoryRepository
import io.github.kalikylee.gaminghub.domain.repository.GameLauncher
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState

    /** O jogo não existe (por exemplo, acabou de ser excluído). */
    data object Missing : DetailUiState

    data class Loaded(
        val game: Game,
        val categories: List<Category>,
        /** `true` se o app associado existe neste aparelho e pode ser aberto. */
        val canLaunch: Boolean,
        /** Selo e motivos, já conferidos com o catálogo e o certificado do app. */
        val provenance: Provenance,
    ) : DetailUiState
}

@HiltViewModel
class GameDetailViewModel @Inject constructor(
    private val games: GameRepository,
    categoryRepository: CategoryRepository,
    private val launcher: GameLauncher,
    private val verifier: GameVerifier,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val gameId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<DetailUiState> = gameId
        .filterNotNull()
        .flatMapLatest { id ->
            // A revisão do catálogo faz o selo ser conferido de novo depois de uma atualização.
            combine(
                games.observeGame(id),
                categoryRepository.observeCategories(),
                catalogRepository.revision,
            ) { game, categories, _ ->
                if (game == null) {
                    DetailUiState.Missing
                } else {
                    DetailUiState.Loaded(
                        game = game,
                        categories = categories.filter { it.id in game.categoryIds },
                        canLaunch = game.packageName?.let(launcher::isInstalled) ?: false,
                        provenance = verifier.provenance(game),
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    fun setGame(id: Long) {
        gameId.value = id
    }

    fun toggleFavorite(game: Game) {
        viewModelScope.launch { games.setFavorite(game.id, !game.isFavorite) }
    }

    fun delete(game: Game) {
        viewModelScope.launch { games.delete(game.id) }
    }

    /** `false` se o app não pôde ser aberto. */
    fun launch(game: Game): Boolean = game.packageName?.let(launcher::launch) ?: false
}
