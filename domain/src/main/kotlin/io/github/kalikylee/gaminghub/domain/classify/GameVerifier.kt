package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.Game
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest

/** De onde vem o catálogo de ports. */
interface CatalogRepository {
    /** Nunca falha: se o catálogo estiver ilegível, devolve um catálogo vazio com os problemas. */
    suspend fun load(): PortCatalog
}

/** Lê, do aparelho, a identidade de um app instalado. */
interface AppIdentityReader {
    /** `null` se o app não estiver instalado (ou não puder ser visto pelo Gaming Hub). */
    suspend fun read(packageName: String): AppIdentity?
}

/** Junta o jogo, o app instalado e o catálogo para decidir o selo. */
class GameVerifier @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val identityReader: AppIdentityReader,
) {
    suspend fun provenance(game: Game): Provenance {
        val catalog = catalogRepository.load()
        val pkg = game.packageName
        val identity = pkg?.let { identityReader.read(it) }
        return provenanceOf(game, verify(pkg, identity, catalog))
    }

    /** Só os selos, para listas grandes. Cada app é lido uma vez. */
    suspend fun badges(games: List<Game>): Map<Long, ProvenanceBadge> {
        val catalog = catalogRepository.load()
        val identities = HashMap<String, AppIdentity?>()
        val result = HashMap<Long, ProvenanceBadge>()
        for (game in games) {
            val pkg = game.packageName
            val identity = if (pkg == null) {
                null
            } else if (identities.containsKey(pkg)) {
                identities[pkg]
            } else {
                identityReader.read(pkg).also { identities[pkg] = it }
            }
            result[game.id] = provenanceOf(game, verify(pkg, identity, catalog)).badge
        }
        return result
    }
}

/** Acompanha uma lista de jogos e devolve o selo verificado de cada um. */
class ObserveBadges @Inject constructor(
    private val verifier: GameVerifier,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(games: Flow<List<Game>>): Flow<Map<Long, ProvenanceBadge>> =
        games.mapLatest { verifier.badges(it) }
}
