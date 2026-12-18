package io.github.kalikylee.gaminghub.domain.usecase

import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class LibrarySummary(
    val totalGames: Int,
    val favoriteGames: Int,
    val favorites: List<Game>,
    val recentlyAdded: List<Game>,
)

/** Resumo usado na tela Início, calculado só com dados reais da biblioteca. */
class ObserveLibrarySummary @Inject constructor(
    private val games: GameRepository,
) {
    operator fun invoke(): Flow<LibrarySummary> = games.observeGames().map { list ->
        val favorites = list.filter { it.isFavorite }
        LibrarySummary(
            totalGames = list.size,
            favoriteGames = favorites.size,
            favorites = favorites.sortedBy { it.name.lowercase() }.take(SHELF_LIMIT),
            recentlyAdded = list.sortedByDescending { it.addedAtEpochMillis }.take(SHELF_LIMIT),
        )
    }

    companion object {
        const val SHELF_LIMIT = 10
    }
}
