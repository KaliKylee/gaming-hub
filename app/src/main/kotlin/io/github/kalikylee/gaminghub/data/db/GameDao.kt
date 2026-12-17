package io.github.kalikylee.gaminghub.data.db

import androidx.room3.Dao
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM game ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<GameEntity>>
}
