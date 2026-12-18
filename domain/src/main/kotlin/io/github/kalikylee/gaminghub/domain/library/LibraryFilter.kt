package io.github.kalikylee.gaminghub.domain.library

import io.github.kalikylee.gaminghub.domain.model.Game
import java.text.Normalizer

/** Ordenações disponíveis. Ordenar por tempo de jogo entra na Fase 4. */
enum class SortOrder { NAME_ASC, NAME_DESC, RECENTLY_ADDED }

data class LibraryFilter(
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val categoryId: Long? = null,
    val sort: SortOrder = SortOrder.NAME_ASC,
) {
    /** `true` quando algum filtro (não a ordenação) está restringindo a lista. */
    val isRestricting: Boolean
        get() = query.isNotBlank() || favoritesOnly || categoryId != null
}

/** Minúsculas e sem acentos, para "pokemon" encontrar "Pokémon". */
fun String.searchKey(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase()
        .trim()

private val DIACRITICS = Regex("\\p{Mn}+")

fun List<Game>.applyFilter(filter: LibraryFilter): List<Game> {
    val query = filter.query.searchKey()
    val filtered = filter { game ->
        (!filter.favoritesOnly || game.isFavorite) &&
            (filter.categoryId == null || filter.categoryId in game.categoryIds) &&
            (query.isEmpty() || game.name.searchKey().contains(query))
    }
    return when (filter.sort) {
        SortOrder.NAME_ASC -> filtered.sortedWith(byName)
        SortOrder.NAME_DESC -> filtered.sortedWith(byName.reversed())
        SortOrder.RECENTLY_ADDED -> filtered.sortedWith(
            compareByDescending<Game> { it.addedAtEpochMillis }.thenBy { it.id },
        )
    }
}

private val byName: Comparator<Game> =
    compareBy<Game> { it.name.searchKey() }.thenBy { it.id }
