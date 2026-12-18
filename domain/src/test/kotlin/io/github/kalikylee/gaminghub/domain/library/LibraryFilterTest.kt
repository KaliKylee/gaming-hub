package io.github.kalikylee.gaminghub.domain.library

import io.github.kalikylee.gaminghub.domain.game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFilterTest {

    private val games = listOf(
        game(id = 1, name = "Pokémon Emerald", addedAt = 300, favorite = true, categories = setOf(10)),
        game(id = 2, name = "celeste", addedAt = 100, categories = setOf(10, 20)),
        game(id = 3, name = "Ábaco Quest", addedAt = 200, favorite = true),
        game(id = 4, name = "Zelda", addedAt = 400),
    )

    private fun names(filter: LibraryFilter) = games.applyFilter(filter).map { it.name }

    @Test
    fun `ordem alfabetica ignora maiusculas e acentos`() {
        assertEquals(
            listOf("Ábaco Quest", "celeste", "Pokémon Emerald", "Zelda"),
            names(LibraryFilter(sort = SortOrder.NAME_ASC)),
        )
    }

    @Test
    fun `ordem alfabetica invertida`() {
        assertEquals(
            listOf("Zelda", "Pokémon Emerald", "celeste", "Ábaco Quest"),
            names(LibraryFilter(sort = SortOrder.NAME_DESC)),
        )
    }

    @Test
    fun `adicionados recentemente primeiro`() {
        assertEquals(
            listOf("Zelda", "Pokémon Emerald", "Ábaco Quest", "celeste"),
            names(LibraryFilter(sort = SortOrder.RECENTLY_ADDED)),
        )
    }

    @Test
    fun `busca sem acento encontra nome com acento`() {
        assertEquals(listOf("Pokémon Emerald"), names(LibraryFilter(query = "pokemon")))
        assertEquals(listOf("Ábaco Quest"), names(LibraryFilter(query = "ABACO")))
    }

    @Test
    fun `busca vazia ou so com espacos nao filtra`() {
        assertEquals(4, names(LibraryFilter(query = "   ")).size)
    }

    @Test
    fun `filtro de favoritos`() {
        assertEquals(listOf("Ábaco Quest", "Pokémon Emerald"), names(LibraryFilter(favoritesOnly = true)))
    }

    @Test
    fun `filtro de categoria e combinado com a busca`() {
        assertEquals(listOf("celeste", "Pokémon Emerald"), names(LibraryFilter(categoryId = 10)))
        assertEquals(listOf("celeste"), names(LibraryFilter(categoryId = 10, query = "cel")))
        assertEquals(emptyList<String>(), names(LibraryFilter(categoryId = 99)))
    }

    @Test
    fun `isRestricting ignora a ordenacao`() {
        assertFalse(LibraryFilter(sort = SortOrder.NAME_DESC).isRestricting)
        assertTrue(LibraryFilter(query = "a").isRestricting)
        assertTrue(LibraryFilter(favoritesOnly = true).isRestricting)
        assertTrue(LibraryFilter(categoryId = 1).isRestricting)
    }
}
