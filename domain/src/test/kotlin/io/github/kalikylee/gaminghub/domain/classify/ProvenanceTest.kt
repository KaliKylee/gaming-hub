package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.game
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProvenanceTest {

    private val pkg = "com.exemplo.jogo"

    @Test
    fun `sem conferencia, app instalado cadastrado automaticamente fica nao verificado`() {
        val result = provenanceOf(game(registration = Registration.AUTOMATIC, packageName = pkg))

        assertEquals(ProvenanceBadge.UNVERIFIED, result.badge)
        assertEquals(
            listOf(ProvenanceReason.ADDED_FROM_INSTALLED_APP, ProvenanceReason.NOT_CHECKED),
            result.reasons,
        )
        assertNull(result.userClassification)
    }

    @Test
    fun `sem conferencia, jogo cadastrado a mao fica adicionado manualmente`() {
        val result = provenanceOf(game(registration = Registration.MANUAL))

        assertEquals(ProvenanceBadge.MANUAL, result.badge)
        assertEquals(listOf(ProvenanceReason.ADDED_BY_USER, ProvenanceReason.NOT_CHECKED), result.reasons)
    }

    @Test
    fun `classificacao informada pelo usuario nunca vira verificada`() {
        val g = game(
            registration = Registration.MANUAL,
            packageName = pkg,
            userClassification = PortClassification.OFFICIAL_PORT,
        )
        val result = provenanceOf(g, verify(pkg, identity(), PortCatalog.EMPTY))

        assertEquals(ProvenanceBadge.MANUAL, result.badge)
        assertEquals(PortClassification.OFFICIAL_PORT, result.userClassification)
        assertEquals(ProvenanceReason.USER_DECLARED_CLASSIFICATION, result.reasons.last())
    }

    @Test
    fun `nome do pacote sozinho nao muda o selo`() {
        val g = game(registration = Registration.AUTOMATIC, packageName = pkg)
        val copy = identity(certificates = setOf(CERT_B))

        val result = provenanceOf(g, verify(pkg, copy, catalogOf(entry(certificates = setOf(CERT_A)))))

        assertEquals(ProvenanceBadge.UNVERIFIED, result.badge)
        assertEquals(ProvenanceReason.CATALOG_CERTIFICATE_MISMATCH, result.reasons.last())
    }

    @Test
    fun `pacote e certificado batendo com port oficial dao o selo oficial`() {
        val g = game(registration = Registration.AUTOMATIC, packageName = pkg)

        val result = provenanceOf(g, verify(pkg, identity(), catalogOf(entry())))

        assertEquals(ProvenanceBadge.OFFICIAL_PORT, result.badge)
        assertEquals(
            listOf(ProvenanceReason.ADDED_FROM_INSTALLED_APP, ProvenanceReason.CATALOG_MATCH),
            result.reasons,
        )
    }

    @Test
    fun `port nao oficial do catalogo da o selo de nao oficial`() {
        val g = game(registration = Registration.AUTOMATIC, packageName = pkg)
        val fan = entry(classification = PortClassification.UNOFFICIAL_PORT, sourceUrl = null)

        assertEquals(ProvenanceBadge.UNOFFICIAL_PORT, provenanceOf(g, verify(pkg, identity(), catalogOf(fan))).badge)
    }

    @Test
    fun `jogo cadastrado a mao e verificado pelo catalogo tambem recebe o selo verificado`() {
        val g = game(registration = Registration.MANUAL, packageName = pkg)

        val result = provenanceOf(g, verify(pkg, identity(), catalogOf(entry())))

        assertEquals(ProvenanceBadge.OFFICIAL_PORT, result.badge)
        assertEquals(ProvenanceReason.ADDED_BY_USER, result.reasons.first())
    }

    @Test
    fun `certificado diferente derruba ate o selo de jogo manual`() {
        val g = game(registration = Registration.MANUAL, packageName = pkg)

        val result = provenanceOf(g, verify(pkg, identity(certificates = setOf(CERT_C)), catalogOf(entry())))

        assertEquals(ProvenanceBadge.UNVERIFIED, result.badge)
    }

    @Test
    fun `cada resultado de conferencia tem seu motivo`() {
        val g = game(registration = Registration.AUTOMATIC, packageName = pkg)
        fun reason(v: Verification) = provenanceOf(g, v).reasons[1]

        assertEquals(ProvenanceReason.NO_APP_ASSOCIATED, reason(Verification.NoApp))
        assertEquals(ProvenanceReason.APP_NOT_INSTALLED, reason(Verification.NotInstalled(pkg)))
        assertEquals(ProvenanceReason.CATALOG_EMPTY, reason(Verification.NotInCatalog(identity(), true)))
        assertEquals(ProvenanceReason.NOT_IN_CATALOG, reason(Verification.NotInCatalog(identity(), false)))
        assertEquals(
            ProvenanceReason.CATALOG_CERTIFICATE_UNREADABLE,
            reason(Verification.CertificateUnreadable(identity(), entry())),
        )
    }
}
