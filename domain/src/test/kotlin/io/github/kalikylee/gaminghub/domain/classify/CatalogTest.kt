package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.PortClassification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {

    private fun raw(
        id: String? = "gta-vc",
        gameName: String? = "Jogo de Teste",
        packageName: String? = "com.exemplo.jogo",
        certs: List<String>? = listOf("AA:".repeat(31) + "AA"),
        classification: String? = "OFFICIAL_PORT",
        developer: String? = "Estúdio",
        sourceUrl: String? = "https://exemplo.com/anuncio",
        notes: String? = null,
    ) = RawCatalogEntry(id, gameName, packageName, certs, classification, developer, sourceUrl, notes)

    private fun invalidReason(r: RawCatalogEntry): String = (r.validate() as EntryCheck.Invalid).reason

    @Test
    fun `entrada oficial completa e valida`() {
        val check = raw().validate() as EntryCheck.Valid

        assertEquals(PortClassification.OFFICIAL_PORT, check.entry.classification)
        assertEquals(setOf(CERT_A), check.entry.certificates)
        assertEquals("https://exemplo.com/anuncio", check.entry.sourceUrl)
    }

    @Test
    fun `port oficial sem fonte e recusado`() {
        assertTrue(invalidReason(raw(sourceUrl = null)).contains("sourceUrl"))
        assertTrue(invalidReason(raw(sourceUrl = "https://")).contains("sourceUrl"))
    }

    @Test
    fun `fonte precisa ser https`() {
        assertTrue(invalidReason(raw(sourceUrl = "http://exemplo.com/x")).contains("https"))
        assertTrue(invalidReason(raw(sourceUrl = "javascript:alert(1)")).contains("https"))
    }

    @Test
    fun `port nao oficial pode ficar sem fonte e o espaco em branco do modelo vira nulo`() {
        val check = raw(classification = "unofficial_port", sourceUrl = "https://").validate() as EntryCheck.Valid

        assertEquals(PortClassification.UNOFFICIAL_PORT, check.entry.classification)
        assertNull(check.entry.sourceUrl)
    }

    @Test
    fun `texto do modelo no campo de classificacao nao vale`() {
        val reason = invalidReason(raw(classification = CatalogTemplate.CLASSIFICATION_PLACEHOLDER))
        assertTrue(reason.contains("OFFICIAL_PORT"))
    }

    @Test
    fun `nao classificado nao e aceito no catalogo`() {
        assertTrue(raw(classification = "UNVERIFIED").validate() is EntryCheck.Invalid)
    }

    @Test
    fun `pacote e certificado invalidos sao recusados`() {
        assertTrue(invalidReason(raw(packageName = "semponto")).contains("packageName"))
        assertTrue(invalidReason(raw(packageName = "com.exemplo..jogo")).contains("packageName"))
        assertTrue(invalidReason(raw(certs = emptyList())).contains("certificateSha256"))
        assertTrue(invalidReason(raw(certs = null)).contains("certificateSha256"))
        assertTrue(invalidReason(raw(certs = listOf("1234"))).contains("certificateSha256"))
    }

    @Test
    fun `id e nome sao obrigatorios`() {
        assertTrue(invalidReason(raw(id = " ")).contains("id"))
        assertTrue(invalidReason(raw(id = "com espaco")).contains("id"))
        assertTrue(invalidReason(raw(gameName = "")).contains("gameName"))
        assertTrue(invalidReason(raw(gameName = "x".repeat(81))).contains("gameName"))
    }

    @Test
    fun `catalogo ignora id repetido e conflito de pacote com certificado`() {
        val first = entry(id = "a")
        val sameId = entry(id = "a", packageName = "com.outro.jogo")
        val conflict = entry(id = "b", classification = PortClassification.UNOFFICIAL_PORT)
        val otherCert = entry(id = "c", certificates = setOf(CERT_B), classification = PortClassification.UNOFFICIAL_PORT)

        val catalog = PortCatalog.of(listOf(first, sameId, conflict, otherCert))

        assertEquals(listOf("a", "c"), catalog.entries.map { it.id })
        assertEquals(2, catalog.problems.size)
        assertEquals(2, catalog.entriesFor("com.exemplo.jogo").size)
        assertTrue(catalog.entriesFor("nao.existe").isEmpty())
    }

    @Test
    fun `catalogo vazio e vazio`() {
        assertTrue(PortCatalog.EMPTY.isEmpty)
        assertEquals(0, PortCatalog.EMPTY.size)
    }
}
