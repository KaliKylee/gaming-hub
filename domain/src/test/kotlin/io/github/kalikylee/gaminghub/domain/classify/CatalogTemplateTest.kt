package io.github.kalikylee.gaminghub.domain.classify

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTemplateTest {

    @Test
    fun `modelo traz pacote, certificado e a classificacao deixada para escolher`() {
        val text = CatalogTemplate.entryFor("Meu Jogo", identity(certificates = setOf(CERT_A)))

        assertTrue(text.contains("\"packageName\": \"com.exemplo.jogo\""))
        assertTrue(text.contains(CertificateFingerprint.format(CERT_A)))
        assertTrue(text.contains(CatalogTemplate.CLASSIFICATION_PLACEHOLDER))
    }

    @Test
    fun `aspas e barras no nome do jogo sao escapadas`() {
        val text = CatalogTemplate.entryFor("O \"Jogo\" \\ novo", identity())

        assertTrue(text.contains("\"gameName\": \"O \\\"Jogo\\\" \\\\ novo\""))
    }

    @Test
    fun `um modelo sem edicao nunca vira uma entrada valida`() {
        // O texto do modelo não é uma classificação aceita, então ninguém é
        // classificado por engano ao colar o modelo sem preencher.
        val raw = RawCatalogEntry(
            id = "com.exemplo.jogo",
            gameName = "Meu Jogo",
            packageName = "com.exemplo.jogo",
            certificateSha256 = listOf(CertificateFingerprint.format(CERT_A)),
            classification = CatalogTemplate.CLASSIFICATION_PLACEHOLDER,
            developer = "",
            sourceUrl = "https://",
            notes = "",
        )
        assertFalse(raw.validate() is EntryCheck.Valid)
    }
}
