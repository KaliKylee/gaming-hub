package io.github.kalikylee.gaminghub.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CategoryDao {

    @Query("SELECT * FROM category ORDER BY name COLLATE NOCASE")
    abstract fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT id FROM category WHERE name = :name COLLATE NOCASE LIMIT 1")
    abstract suspend fun findIdByName(name: String): Long?

    @Insert
    abstract suspend fun insert(category: CategoryEntity): Long

    @Query("DELETE FROM game_category WHERE category_id = :id")
    abstract suspend fun deleteLinks(id: Long)

    @Query("DELETE FROM category WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Transaction
    open suspend fun createIfAbsent(name: String): Long =
        findIdByName(name) ?: insert(CategoryEntity(name = name))

    @Transaction
    open suspend fun deleteWithLinks(id: Long) {
        deleteLinks(id)
        deleteById(id)
    }
}
