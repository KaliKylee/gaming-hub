package io.github.kalikylee.gaminghub.domain.usecase

import io.github.kalikylee.gaminghub.domain.FakeGameRepository
import io.github.kalikylee.gaminghub.domain.game
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveLibrarySummaryTest {

    @Test
    fun `biblioteca vazia gera resumo zerado`() = runBlocking {
        val summary = ObserveLibrarySummary(FakeGameRepository())().first()

        assertEquals(0, summary.totalGames)
        assertEquals(0, summary.favoriteGames)
        assertTrue(summary.favorites.isEmpty())
        assertTrue(summary.recentlyAdded.isEmpty())
    }

    @Test
    fun `conta favoritos e ordena os mais recentes primeiro`() = runBlocking {
        val games = (1L..12L).map { game(id = it, addedAt = it * 100, favorite = it % 2 == 0L) }

        val summary = ObserveLibrarySummary(FakeGameRepository(games))().first()

        assertEquals(12, summary.totalGames)
        assertEquals(6, summary.favoriteGames)
        assertEquals((12L downTo 3L).toList(), summary.recentlyAdded.map { it.id })
        assertTrue(summary.favorites.all { it.isFavorite })
    }

    @Test
    fun `favoritos saem em ordem alfabetica`() = runBlocking {
        val games = listOf(
            game(id = 1, name = "zelda", favorite = true),
            game(id = 2, name = "Celeste", favorite = true),
            game(id = 3, name = "Outro", favorite = false),
        )

        val summary = ObserveLibrarySummary(FakeGameRepository(games))().first()

        assertEquals(listOf("Celeste", "zelda"), summary.favorites.map { it.name })
    }
}
