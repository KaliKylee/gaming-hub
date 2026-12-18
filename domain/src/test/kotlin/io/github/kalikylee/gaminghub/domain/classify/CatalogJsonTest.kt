package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.PortClassification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogJsonTest {

    private val certA = CertificateFingerprint.format(CERT_A)

    private fun file(entries: String, version: String = "1") =
        """{ "schemaVersion": $version, "entries": [ $entries ] }"""

    private fun entryJson(id: String = "jogo", classification: String = "OFFICIAL_PORT", extra: String = "") =
        """
        { "id": "$id", "gameName": "Jogo", "packageName": "com.exemplo.$id",
          "certificateSha256": ["$certA"], "classification": "$classification",
          "sourceUrl": "https://exemplo.com/fonte" $extra }
        """.trimIndent()

    @Test
    fun `catalogo vazio e valido`() {
        val catalog = CatalogJson.parse(file(""))

        assertTrue(catalog.isEmpty)
        assertTrue(catalog.problems.isEmpty())
    }

    @Test
    fun `le entradas validas e ignora campos desconhecidos`() {
        val catalog = CatalogJson.parse(file(entryJson(extra = ""","futuro": 123""")))

        assertEquals(1, catalog.size)
        val e = catalog.entries.single()
        assertEquals(PortClassification.OFFICIAL_PORT, e.classification)
        assertEquals(setOf(CERT_A), e.certificates)
    }

    @Test
    fun `uma entrada ruim nao derruba as outras`() {
        val bad = """{ "id": "ruim", "gameName": "X", "packageName": "semponto", "certificateSha256": ["$certA"], "classification": "OFFICIAL_PORT" }"""
        val wrongType = """{ "id": 5, "gameName": "X" }"""

        val catalog = CatalogJson.parse(file("${entryJson("bom")}, $bad, $wrongType"))

        assertEquals(listOf("bom"), catalog.entries.map { it.id })
        assertEquals(2, catalog.problems.size)
        assertTrue(catalog.problems[0].startsWith("Entrada 2"))
        assertTrue(catalog.problems[1].startsWith("Entrada 3"))
    }

    @Test
    fun `json invalido resulta em catalogo vazio com aviso`() {
        val catalog = CatalogJson.parse("isto nao e json")

        assertTrue(catalog.isEmpty)
        assertEquals(1, catalog.problems.size)
    }

    @Test
    fun `versao desconhecida nao e interpretada`() {
        val catalog = CatalogJson.parse(file(entryJson(), version = "2"))

        assertTrue(catalog.isEmpty)
        assertTrue(catalog.problems.single().contains("Versão"))
    }

    @Test
    fun `arquivo sem lista de entradas e sem versao e recusado`() {
        assertTrue(CatalogJson.parse("""{ "schemaVersion": 1 }""").problems.isNotEmpty())
        assertTrue(CatalogJson.parse("""{ "entries": [] }""").problems.isNotEmpty())
        assertTrue(CatalogJson.parse("[]").problems.isNotEmpty())
    }

    @Test
    fun `le a versao do catalogo e usa zero quando ela falta`() {
        assertEquals(7, CatalogJson.parse("""{ "schemaVersion": 1, "catalogVersion": 7, "entries": [] }""").version)
        assertEquals(0, CatalogJson.parse(file("")).version)
    }

    @Test
    fun `versao do catalogo negativa e recusada`() {
        val catalog = CatalogJson.parse("""{ "schemaVersion": 1, "catalogVersion": -1, "entries": [] }""")

        assertTrue(!catalog.isReadable)
    }

    @Test
    fun `arquivo ilegivel e marcado como ilegivel e entrada ruim nao`() {
        assertTrue(!CatalogJson.parse("isto nao e json").isReadable)
        assertTrue(CatalogJson.parse(file("""{ "id": 5 }""")).isReadable)
    }

    @Test
    fun `o modelo copiado do app funciona depois de preenchido`() {
        val template = CatalogTemplate.entryFor("Meu \"Jogo\"", identity(certificates = setOf(CERT_A, CERT_B)))
        val edited = template
            .replace(CatalogTemplate.CLASSIFICATION_PLACEHOLDER, "UNOFFICIAL_PORT")

        val catalog = CatalogJson.parse(file(edited))

        val e = catalog.entries.single()
        assertEquals("Meu \"Jogo\"", e.gameName)
        assertEquals(setOf(CERT_A, CERT_B), e.certificates)
        assertEquals(PortClassification.UNOFFICIAL_PORT, e.classification)
    }

    @Test
    fun `o modelo sem preencher e rejeitado pelo catalogo`() {
        val template = CatalogTemplate.entryFor("Meu Jogo", identity())

        val catalog = CatalogJson.parse(file(template))

        assertTrue(catalog.isEmpty)
        assertEquals(1, catalog.problems.size)
    }
}
