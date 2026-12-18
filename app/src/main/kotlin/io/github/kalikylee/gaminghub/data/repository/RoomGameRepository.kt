package io.github.kalikylee.gaminghub.data.repository

import io.github.kalikylee.gaminghub.data.covers.CoverStore
import io.github.kalikylee.gaminghub.data.db.GameDao
import io.github.kalikylee.gaminghub.data.db.GameEntity
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.GameDraft
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class RoomGameRepository @Inject constructor(
    private val dao: GameDao,
    private val covers: CoverStore,
) : GameRepository {

    override fun observeGames(): Flow<List<Game>> =
        combine(dao.observeAll(), dao.observeLinks()) { games, links ->
            val categoriesByGame = links.groupBy({ it.gameId }, { it.categoryId })
            games.map { it.toDomain(categoriesByGame[it.id].orEmpty().toSet()) }
        }

    override fun observeGame(id: Long): Flow<Game?> =
        combine(dao.observeById(id), dao.observeLinks()) { game, links ->
            game?.toDomain(links.filter { it.gameId == id }.map { it.categoryId }.toSet())
        }

    override suspend fun add(draft: GameDraft, registration: Registration): Long {
        val clean = draft.normalized()
        require(clean.validate() == null) { "Rascunho inválido: ${clean.validate()}" }
        val entity = GameEntity(
            name = clean.name,
            coverUri = clean.coverPath,
            developer = clean.developer,
            publisher = clean.publisher,
            description = clean.description,
            sourcePlatform = clean.sourcePlatform,
            packageName = clean.packageName,
            registration = registration.name,
            userClassification = clean.userClassification?.name,
            isFavorite = false,
            addedAt = System.currentTimeMillis(),
        )
        return dao.insertWithCategories(entity, clean.categoryIds)
    }

    override suspend fun update(id: Long, draft: GameDraft) {
        val clean = draft.normalized()
        require(clean.validate() == null) { "Rascunho inválido: ${clean.validate()}" }
        val existing = dao.getById(id) ?: return
        val updated = existing.copy(
            name = clean.name,
            coverUri = clean.coverPath,
            developer = clean.developer,
            publisher = clean.publisher,
            description = clean.description,
            sourcePlatform = clean.sourcePlatform,
            packageName = clean.packageName,
            userClassification = clean.userClassification?.name,
        )
        dao.updateWithCategories(updated, clean.categoryIds)
        // A capa antiga só é apagada depois de o banco apontar para a nova.
        if (existing.coverUri != clean.coverPath) covers.delete(existing.coverUri)
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }

    override suspend fun delete(id: Long) {
        val cover = dao.getById(id)?.coverUri
        dao.deleteWithLinks(id)
        covers.delete(cover)
    }

    private fun GameEntity.toDomain(categoryIds: Set<Long>) = Game(
        id = id,
        name = name,
        coverPath = coverUri,
        developer = developer,
        publisher = publisher,
        description = description,
        sourcePlatform = sourcePlatform,
        packageName = packageName,
        registration = Registration.entries.firstOrNull { it.name == registration }
            ?: Registration.MANUAL,
        userClassification = PortClassification.entries.firstOrNull { it.name == userClassification },
        isFavorite = isFavorite,
        addedAtEpochMillis = addedAt,
        categoryIds = categoryIds,
    )
}
