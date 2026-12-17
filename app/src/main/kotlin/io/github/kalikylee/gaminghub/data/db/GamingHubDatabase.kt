package io.github.kalikylee.gaminghub.data.db

import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * Regra do projeto: toda mudança no banco ganha uma nova versão e uma migração
 * explícita. Nunca usar migração destrutiva, para não apagar os dados do usuário.
 */
@Database(entities = [GameEntity::class], version = 1, exportSchema = true)
abstract class GamingHubDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
}
