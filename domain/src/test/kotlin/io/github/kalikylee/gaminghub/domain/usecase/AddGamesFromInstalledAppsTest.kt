package io.github.kalikylee.gaminghub.domain.usecase

import io.github.kalikylee.gaminghub.domain.FakeGameRepository
import io.github.kalikylee.gaminghub.domain.game
import io.github.kalikylee.gaminghub.domain.model.InstalledApp
import io.github.kalikylee.gaminghub.domain.model.Registration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddGamesFromInstalledAppsTest {

    @Test
    fun `adiciona so nome e pacote e marca como automatico`() = runBlocking {
        val repo = FakeGameRepository()

        val added = AddGamesFromInstalledApps(repo)(listOf(InstalledApp("com.exemplo.jogo", "  Meu Jogo  ")))

        assertEquals(1, added)
        val saved = repo.current.single()
        assertEquals("Meu Jogo", saved.name)
        assertEquals("com.exemplo.jogo", saved.packageName)
        assertEquals(Registration.AUTOMATIC, saved.registration)
        assertNull(saved.developer)
        assertNull(saved.sourcePlatform)
    }

    @Test
    fun `ignora apps que ja estao na biblioteca e repetidos na selecao`() = runBlocking {
        val repo = FakeGameRepository(listOf(game(id = 1, packageName = "com.a")))
        val apps = listOf(
            InstalledApp("com.a", "A"),
            InstalledApp("com.b", "B"),
            InstalledApp("com.b", "B de novo"),
        )

        val added = AddGamesFromInstalledApps(repo)(apps)

        assertEquals(1, added)
        assertEquals(listOf("com.a", "com.b"), repo.current.map { it.packageName })
    }

    @Test
    fun `ignora app sem nome`() = runBlocking {
        val repo = FakeGameRepository()

        val added = AddGamesFromInstalledApps(repo)(listOf(InstalledApp("com.c", "   ")))

        assertEquals(0, added)
        assertEquals(0, repo.current.size)
    }
}
