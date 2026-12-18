package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.FakeGameRepository
import io.github.kalikylee.gaminghub.domain.game
import io.github.kalikylee.gaminghub.domain.model.Registration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GameVerifierTest {

    private val pkg = "com.exemplo.jogo"

    @Test
    fun `provenance usa catalogo e identidade do app`() = runBlocking {
        val verifier = GameVerifier(
            FakeCatalogRepository(catalogOf(entry())),
            FakeAppIdentityReader(mapOf(pkg to identity())),
        )

        val result = verifier.provenance(game(packageName = pkg, registration = Registration.AUTOMATIC))

        assertEquals(ProvenanceBadge.OFFICIAL_PORT, result.badge)
    }

    @Test
    fun `badges le cada app uma unica vez`() = runBlocking {
        val reader = FakeAppIdentityReader(mapOf(pkg to identity()))
        val verifier = GameVerifier(FakeCatalogRepository(catalogOf(entry())), reader)
        val games = listOf(
            game(id = 1, packageName = pkg, registration = Registration.AUTOMATIC),
            game(id = 2, packageName = pkg, registration = Registration.MANUAL),
            game(id = 3, packageName = "com.nao.instalado", registration = Registration.AUTOMATIC),
            game(id = 4, registration = Registration.MANUAL),
        )

        val badges = verifier.badges(games)

        assertEquals(
            mapOf(
                1L to ProvenanceBadge.OFFICIAL_PORT,
                2L to ProvenanceBadge.OFFICIAL_PORT,
                3L to ProvenanceBadge.UNVERIFIED,
                4L to ProvenanceBadge.MANUAL,
            ),
            badges,
        )
        assertEquals(listOf(pkg, "com.nao.instalado"), reader.reads)
    }

    @Test
    fun `catalogo vazio deixa todos sem verificacao`() = runBlocking {
        val verifier = GameVerifier(
            FakeCatalogRepository(PortCatalog.EMPTY),
            FakeAppIdentityReader(mapOf(pkg to identity())),
        )

        val badges = verifier.badges(listOf(game(id = 1, packageName = pkg, registration = Registration.AUTOMATIC)))

        assertEquals(mapOf(1L to ProvenanceBadge.UNVERIFIED), badges)
    }

    @Test
    fun `ObserveBadges acompanha a lista de jogos`() = runBlocking {
        val repo = FakeGameRepository(listOf(game(id = 1, packageName = pkg, registration = Registration.AUTOMATIC)))
        val catalogs = FakeCatalogRepository(catalogOf(entry()))
        val observe = ObserveBadges(
            GameVerifier(catalogs, FakeAppIdentityReader(mapOf(pkg to identity()))),
            catalogs,
        )

        val first = observe(repo.observeGames()).first()

        assertEquals(mapOf(1L to ProvenanceBadge.OFFICIAL_PORT), first)
    }

    @Test
    fun `ObserveBadges recalcula quando o catalogo muda`() = runBlocking {
        val repo = FakeGameRepository(listOf(game(id = 1, packageName = pkg, registration = Registration.AUTOMATIC)))
        val catalogs = FakeCatalogRepository(PortCatalog.EMPTY)
        val observe = ObserveBadges(
            GameVerifier(catalogs, FakeAppIdentityReader(mapOf(pkg to identity()))),
            catalogs,
        )
        val seen = mutableListOf<Map<Long, ProvenanceBadge>>()

        val job = launch(Dispatchers.Unconfined) { observe(repo.observeGames()).collect { seen += it } }
        catalogs.catalog = catalogOf(entry())
        catalogs.reload()
        job.cancel()

        assertEquals(
            listOf(
                mapOf(1L to ProvenanceBadge.UNVERIFIED),
                mapOf(1L to ProvenanceBadge.OFFICIAL_PORT),
            ),
            seen,
        )
    }
}
