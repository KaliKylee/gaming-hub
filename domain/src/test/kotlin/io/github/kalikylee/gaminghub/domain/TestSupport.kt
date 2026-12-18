package io.github.kalikylee.gaminghub.domain

import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.GameDraft
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

fun game(
    id: Long = 1,
    name: String = "Jogo $id",
    addedAt: Long = id * 100,
    favorite: Boolean = false,
    categories: Set<Long> = emptySet(),
    packageName: String? = null,
    registration: Registration = Registration.MANUAL,
    userClassification: PortClassification? = null,
) = Game(
    id = id,
    name = name,
    coverPath = null,
    developer = null,
    publisher = null,
    description = null,
    sourcePlatform = null,
    packageName = packageName,
    registration = registration,
    userClassification = userClassification,
    isFavorite = favorite,
    addedAtEpochMillis = addedAt,
    categoryIds = categories,
)

/** Repositório em memória, só para testes. */
class FakeGameRepository(initial: List<Game> = emptyList()) : GameRepository {
    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    val current: List<Game> get() = state.value

    override fun observeGames(): Flow<List<Game>> = state

    override fun observeGame(id: Long): Flow<Game?> = state.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun add(draft: GameDraft, registration: Registration): Long {
        require(draft.validate() == null) { "rascunho inválido" }
        val id = nextId++
        state.value = state.value + game(
            id = id,
            name = draft.name,
            packageName = draft.packageName,
            registration = registration,
        )
        return id
    }

    override suspend fun update(id: Long, draft: GameDraft) {
        state.value = state.value.map { if (it.id == id) it.copy(name = draft.name) else it }
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        state.value = state.value.map { if (it.id == id) it.copy(isFavorite = favorite) else it }
    }

    override suspend fun delete(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }
}
