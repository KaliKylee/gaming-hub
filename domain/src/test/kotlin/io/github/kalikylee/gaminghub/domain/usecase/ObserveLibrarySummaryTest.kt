package io.github.kalikylee.gaminghub.domain.usecase

import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.Registration
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveLibrarySummaryTest {

    @Test
    fun `biblioteca vazia gera resumo zerado`() = runBlocking {
        val summary = summaryOf(emptyList())

        assertEquals(0, summary.totalGames)
        assertEquals(0, summary.favoriteGames)
        assertTrue(summary.recentlyAdded.isEmpty())
    }

    @Test
    fun `conta favoritos e ordena os mais recentes primeiro`() = runBlocking {
        val games = (1L..7L).map { game(id = it, addedAt = it * 100, favorite = it % 2 == 0L) }

        val summary = summaryOf(games)

        assertEquals(7, summary.totalGames)
        assertEquals(3, summary.favoriteGames)
        assertEquals(listOf(7L, 6L, 5L, 4L, 3L), summary.recentlyAdded.map { it.id })
    }

    private suspend fun summaryOf(games: List<Game>): LibrarySummary {
        val repository = object : GameRepository {
            override fun observeGames(): Flow<List<Game>> = flowOf(games)
        }
        return ObserveLibrarySummary(repository)().first()
    }

    private fun game(id: Long, addedAt: Long, favorite: Boolean) = Game(
        id = id,
        name = "Jogo $id",
        coverUri = null,
        developer = null,
        publisher = null,
        description = null,
        sourcePlatform = null,
        packageName = null,
        registration = Registration.MANUAL,
        userClassification = null,
        isFavorite = favorite,
        addedAtEpochMillis = addedAt,
    )
}
