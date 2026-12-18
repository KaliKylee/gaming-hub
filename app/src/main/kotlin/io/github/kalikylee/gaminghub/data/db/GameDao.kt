package io.github.kalikylee.gaminghub.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class GameDao {

    @Query("SELECT * FROM game")
    abstract fun observeAll(): Flow<List<GameEntity>>

    @Query("SELECT * FROM game WHERE id = :id")
    abstract fun observeById(id: Long): Flow<GameEntity?>

    @Query("SELECT * FROM game_category")
    abstract fun observeLinks(): Flow<List<GameCategoryEntity>>

    @Query("SELECT * FROM game WHERE id = :id")
    abstract suspend fun getById(id: Long): GameEntity?

    @Query("UPDATE game SET is_favorite = :favorite WHERE id = :id")
    abstract suspend fun setFavorite(id: Long, favorite: Boolean)

    @Insert
    abstract suspend fun insertGame(game: GameEntity): Long

    @Update
    abstract suspend fun updateGame(game: GameEntity)

    @Insert
    abstract suspend fun insertLinks(links: List<GameCategoryEntity>)

    @Query("DELETE FROM game_category WHERE game_id = :gameId")
    abstract suspend fun deleteLinks(gameId: Long)

    @Query("DELETE FROM game WHERE id = :id")
    abstract suspend fun deleteGame(id: Long)

    // Ignora categorias apagadas enquanto o formulário estava aberto.
    @Query("SELECT id FROM category WHERE id IN (:ids)")
    abstract suspend fun existingCategoryIds(ids: List<Long>): List<Long>

    @Transaction
    open suspend fun insertWithCategories(game: GameEntity, categoryIds: Set<Long>): Long {
        val id = insertGame(game)
        replaceLinks(id, categoryIds)
        return id
    }

    @Transaction
    open suspend fun updateWithCategories(game: GameEntity, categoryIds: Set<Long>) {
        updateGame(game)
        replaceLinks(game.id, categoryIds)
    }

    @Transaction
    open suspend fun deleteWithLinks(id: Long) {
        deleteLinks(id)
        deleteGame(id)
    }

    private suspend fun replaceLinks(gameId: Long, categoryIds: Set<Long>) {
        deleteLinks(gameId)
        if (categoryIds.isEmpty()) return
        val valid = existingCategoryIds(categoryIds.toList())
        if (valid.isNotEmpty()) insertLinks(valid.map { GameCategoryEntity(gameId, it) })
    }
}
