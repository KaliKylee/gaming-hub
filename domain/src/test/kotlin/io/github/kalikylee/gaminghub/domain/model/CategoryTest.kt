package io.github.kalikylee.gaminghub.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryTest {

    @Test
    fun `nome valido perde os espacos das pontas`() {
        assertEquals("Ação", Category.cleanName("  Ação "))
    }

    @Test
    fun `nome vazio ou so com espacos e rejeitado`() {
        assertNull(Category.cleanName(""))
        assertNull(Category.cleanName("   "))
    }

    @Test
    fun `nome longo demais e rejeitado`() {
        assertEquals("a".repeat(Category.MAX_NAME), Category.cleanName("a".repeat(Category.MAX_NAME)))
        assertNull(Category.cleanName("a".repeat(Category.MAX_NAME + 1)))
    }
}
