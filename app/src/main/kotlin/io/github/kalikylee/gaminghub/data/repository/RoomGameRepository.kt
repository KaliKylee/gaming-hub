package io.github.kalikylee.gaminghub.data.repository

import io.github.kalikylee.gaminghub.data.db.GameDao
import io.github.kalikylee.gaminghub.data.db.GameEntity
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomGameRepository @Inject constructor(
    private val dao: GameDao,
) : GameRepository {

    override fun observeGames(): Flow<List<Game>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    private fun GameEntity.toDomain() = Game(
        id = id,
        name = name,
        coverUri = coverUri,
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
    )
}
