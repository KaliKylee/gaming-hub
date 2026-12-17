package io.github.kalikylee.gaminghub.domain.usecase

import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class LibrarySummary(
    val totalGames: Int,
    val favoriteGames: Int,
    val recentlyAdded: List<Game>,
)

/** Resumo usado na tela Início, calculado só com dados reais da biblioteca. */
class ObserveLibrarySummary @Inject constructor(
    private val games: GameRepository,
) {
    operator fun invoke(): Flow<LibrarySummary> = games.observeGames().map { list ->
        LibrarySummary(
            totalGames = list.size,
            favoriteGames = list.count { it.isFavorite },
            recentlyAdded = list.sortedByDescending { it.addedAtEpochMillis }.take(RECENT_LIMIT),
        )
    }

    companion object {
        const val RECENT_LIMIT = 5
    }
}
