package io.github.kalikylee.gaminghub.data.db

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * Regra do projeto: toda mudança no banco ganha uma nova versão e uma migração
 * explícita. Nunca usar migração destrutiva, para não apagar os dados do usuário.
 *
 * Versão 1: tabela `game`.
 * Versão 2: tabelas `category` e `game_category` (migração automática, só cria tabelas).
 *
 * O arquivo `app/schemas/.../N.json` de cada versão publicada precisa ficar no repositório.
 */
@Database(
    entities = [GameEntity::class, CategoryEntity::class, GameCategoryEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class GamingHubDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun categoryDao(): CategoryDao
}
