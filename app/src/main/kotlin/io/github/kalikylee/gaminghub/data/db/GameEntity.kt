package io.github.kalikylee.gaminghub.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(tableName = "game", indices = [Index("package_name")])
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    // Caminho relativo da capa dentro do armazenamento privado do app (ex.: covers/abc.jpg).
    // O nome da coluna ficou "cover_uri" desde a versão 1 do banco, para não exigir migração.
    @ColumnInfo(name = "cover_uri") val coverUri: String?,
    val developer: String?,
    val publisher: String?,
    val description: String?,
    @ColumnInfo(name = "source_platform") val sourcePlatform: String?,
    // Não é único: vários jogos podem abrir pelo mesmo app (um emulador, por exemplo).
    @ColumnInfo(name = "package_name") val packageName: String?,
    val registration: String,
    @ColumnInfo(name = "user_classification") val userClassification: String?,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)
