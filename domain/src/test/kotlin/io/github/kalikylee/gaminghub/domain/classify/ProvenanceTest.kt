package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.game
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProvenanceTest {

    @Test
    fun `app instalado cadastrado automaticamente fica nao verificado`() {
        val result = provenanceOf(game(registration = Registration.AUTOMATIC, packageName = "com.a"))

        assertEquals(ProvenanceBadge.UNVERIFIED, result.badge)
        assertEquals(
            listOf(ProvenanceReason.ADDED_FROM_INSTALLED_APP, ProvenanceReason.NO_CATALOG_VERIFICATION_YET),
            result.reasons,
        )
        assertNull(result.userClassification)
    }

    @Test
    fun `jogo cadastrado a mao fica adicionado manualmente`() {
        val result = provenanceOf(game(registration = Registration.MANUAL))

        assertEquals(ProvenanceBadge.MANUAL, result.badge)
        assertEquals(
            listOf(ProvenanceReason.ADDED_BY_USER, ProvenanceReason.NO_CATALOG_VERIFICATION_YET),
            result.reasons,
        )
    }

    @Test
    fun `classificacao informada pelo usuario nunca vira verificada`() {
        val result = provenanceOf(
            game(registration = Registration.MANUAL, userClassification = PortClassification.OFFICIAL_PORT),
        )

        assertEquals(ProvenanceBadge.MANUAL, result.badge)
        assertEquals(PortClassification.OFFICIAL_PORT, result.userClassification)
        assertEquals(ProvenanceReason.USER_DECLARED_CLASSIFICATION, result.reasons.last())
    }

    @Test
    fun `nome do pacote sozinho nao muda o selo`() {
        val official = provenanceOf(
            game(registration = Registration.AUTOMATIC, packageName = "com.rockstargames.gtavc"),
        )
        assertEquals(ProvenanceBadge.UNVERIFIED, official.badge)
    }
}
