package io.github.kalikylee.gaminghub.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.kalikylee.gaminghub.domain.classify.ObserveBadges
import io.github.kalikylee.gaminghub.domain.classify.ProvenanceBadge
import io.github.kalikylee.gaminghub.domain.library.LibraryFilter
import io.github.kalikylee.gaminghub.domain.library.SortOrder
import io.github.kalikylee.gaminghub.domain.library.applyFilter
import io.github.kalikylee.gaminghub.domain.model.Category
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.repository.CategoryRepository
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    /** Jogos já filtrados e ordenados. */
    val games: List<Game>,
    /** Total de jogos na biblioteca, sem filtro. */
    val totalGames: Int,
    val categories: List<Category>,
    val filter: LibraryFilter,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val categoryRepository: CategoryRepository,
    observeBadges: ObserveBadges,
) : ViewModel() {

    /**
     * Selos verificados (catálogo + certificado). Chegam um pouco depois da lista; até lá
     * a tela mostra o selo sem verificação, que nunca promete mais do que sabe.
     */
    val badges: StateFlow<Map<Long, ProvenanceBadge>> = observeBadges(gameRepository.observeGames())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val filter = MutableStateFlow(LibraryFilter())

    val state: StateFlow<LibraryUiState?> = combine(
        gameRepository.observeGames(),
        categoryRepository.observeCategories(),
        filter,
    ) { all, categories, current ->
        // Se a categoria escolhida foi excluída, o filtro dela deixa de valer.
        val effective = if (current.categoryId != null && categories.none { it.id == current.categoryId }) {
            current.copy(categoryId = null)
        } else {
            current
        }
        LibraryUiState(all.applyFilter(effective), all.size, categories, effective)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(query: String) = filter.update { it.copy(query = query) }

    fun setSort(sort: SortOrder) = filter.update { it.copy(sort = sort) }

    fun toggleFavoritesOnly() = filter.update { it.copy(favoritesOnly = !it.favoritesOnly) }

    /** Escolher a categoria já escolhida desliga o filtro. */
    fun toggleCategory(id: Long) = filter.update {
        it.copy(categoryId = if (it.categoryId == id) null else id)
    }

    /** Tira favoritos e categoria; mantém a busca e a ordenação. */
    fun showAll() = filter.update { it.copy(favoritesOnly = false, categoryId = null) }

    fun clearFilters() = filter.update { it.copy(query = "", favoritesOnly = false, categoryId = null) }

    fun toggleFavorite(game: Game) {
        viewModelScope.launch { gameRepository.setFavorite(game.id, !game.isFavorite) }
    }

    fun createCategory(name: String) {
        if (Category.cleanName(name) == null) return
        viewModelScope.launch { categoryRepository.create(name) }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { categoryRepository.delete(id) }
    }
}
