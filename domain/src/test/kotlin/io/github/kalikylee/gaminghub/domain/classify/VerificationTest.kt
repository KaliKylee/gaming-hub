package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.PortClassification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationTest {

    private val pkg = "com.exemplo.jogo"

    @Test
    fun `jogo sem app associado nao tem o que conferir`() {
        assertEquals(Verification.NoApp, verify(null, null, catalogOf(entry())))
    }

    @Test
    fun `app que nao esta instalado nao e verificado`() {
        assertEquals(Verification.NotInstalled(pkg), verify(pkg, null, catalogOf(entry())))
    }

    @Test
    fun `catalogo vazio nao verifica nada`() {
        val result = verify(pkg, identity(), PortCatalog.EMPTY)
        assertEquals(Verification.NotInCatalog(identity(), catalogIsEmpty = true), result)
    }

    @Test
    fun `app fora do catalogo fica nao verificado`() {
        val result = verify(pkg, identity(), catalogOf(entry(packageName = "com.outro.jogo")))
        assertEquals(Verification.NotInCatalog(identity(), catalogIsEmpty = false), result)
    }

    @Test
    fun `pacote e certificado iguais verificam`() {
        val e = entry()
        assertEquals(Verification.Matched(identity(), e), verify(pkg, identity(), catalogOf(e)))
    }

    @Test
    fun `o nome do pacote sozinho nunca verifica`() {
        val e = entry(certificates = setOf(CERT_A))
        val copy = identity(certificates = setOf(CERT_B))

        val result = verify(pkg, copy, catalogOf(e))

        assertEquals(Verification.CertificateMismatch(copy, e), result)
    }

    @Test
    fun `pacote no catalogo com certificado ilegivel nao verifica`() {
        val e = entry()
        val unreadable = identity(certificates = emptySet())

        assertEquals(Verification.CertificateUnreadable(unreadable, e), verify(pkg, unreadable, catalogOf(e)))
    }

    @Test
    fun `app com mais de um assinante exige que todos estejam na entrada`() {
        val e = entry(certificates = setOf(CERT_A, CERT_B))

        assertTrue(verify(pkg, identity(certificates = setOf(CERT_A, CERT_B)), catalogOf(e)) is Verification.Matched)
        assertTrue(verify(pkg, identity(certificates = setOf(CERT_A)), catalogOf(e)) is Verification.Matched)
        // Um assinante extra, que a entrada não conhece, derruba a verificação.
        assertTrue(
            verify(pkg, identity(certificates = setOf(CERT_A, CERT_C)), catalogOf(e)) is Verification.CertificateMismatch,
        )
    }

    @Test
    fun `escolhe a entrada cujo certificado bate quando ha mais de uma para o mesmo pacote`() {
        val official = entry(id = "oficial", certificates = setOf(CERT_A))
        val unofficial = entry(
            id = "fan",
            certificates = setOf(CERT_B),
            classification = PortClassification.UNOFFICIAL_PORT,
        )

        val result = verify(pkg, identity(certificates = setOf(CERT_B)), catalogOf(official, unofficial))

        assertEquals(Verification.Matched(identity(certificates = setOf(CERT_B)), unofficial), result)
    }

    @Test
    fun `o instalador e so informativo e nao muda o resultado`() {
        val fromPlay = identity(installer = "com.android.vending")
        assertTrue(verify(pkg, fromPlay, PortCatalog.EMPTY) is Verification.NotInCatalog)
        assertTrue(verify(pkg, fromPlay, catalogOf(entry())) is Verification.Matched)
    }
}
