package io.github.kalikylee.gaminghub.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameDraftTest {

    @Test
    fun `normaliza espacos e troca texto vazio por nulo`() {
        val draft = GameDraft(
            name = "  Celeste ",
            developer = "  ",
            description = " Plataforma ",
            sourcePlatform = "",
            packageName = " com.a ",
        ).normalized()

        assertEquals("Celeste", draft.name)
        assertNull(draft.developer)
        assertEquals("Plataforma", draft.description)
        assertNull(draft.sourcePlatform)
        assertEquals("com.a", draft.packageName)
    }

    @Test
    fun `nome vazio e invalido`() {
        assertEquals(DraftError.NAME_BLANK, GameDraft(name = "   ").validate())
    }

    @Test
    fun `nome muito longo e invalido`() {
        assertEquals(DraftError.NAME_TOO_LONG, GameDraft(name = "a".repeat(GameDraft.MAX_NAME + 1)).validate())
        assertNull(GameDraft(name = "a".repeat(GameDraft.MAX_NAME)).validate())
    }

    @Test
    fun `textos longos demais sao invalidos`() {
        assertEquals(
            DraftError.TEXT_TOO_LONG,
            GameDraft(name = "x", developer = "d".repeat(GameDraft.MAX_SHORT_TEXT + 1)).validate(),
        )
        assertEquals(
            DraftError.TEXT_TOO_LONG,
            GameDraft(name = "x", description = "d".repeat(GameDraft.MAX_DESCRIPTION + 1)).validate(),
        )
    }

    @Test
    fun `rascunho minimo e valido`() {
        assertNull(GameDraft(name = "x").validate())
    }
}
