package io.github.kalikylee.gaminghub.domain.classify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CertificateFingerprintTest {

    @Test
    fun `aceita o formato do keytool com dois pontos`() {
        val raw = "aa:".repeat(31) + "aa"
        assertEquals(CERT_A, CertificateFingerprint.normalize(raw))
    }

    @Test
    fun `aceita minusculas, espacos e sem separador`() {
        assertEquals(CERT_B, CertificateFingerprint.normalize("  " + "b".repeat(64) + " \n"))
        assertEquals(CERT_B, CertificateFingerprint.normalize("bb ".repeat(32)))
    }

    @Test
    fun `rejeita tamanho errado e caracteres que nao sao hexadecimais`() {
        assertNull(CertificateFingerprint.normalize("AA:BB"))
        assertNull(CertificateFingerprint.normalize("G".repeat(64)))
        assertNull(CertificateFingerprint.normalize("A".repeat(65)))
        assertNull(CertificateFingerprint.normalize(""))
    }

    @Test
    fun `calcula o SHA-256 de um conteudo conhecido`() {
        // Valor de referência do SHA-256 de "abc" (FIPS 180-2).
        assertEquals(
            "BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD",
            CertificateFingerprint.ofCertificate("abc".toByteArray()),
        )
    }

    @Test
    fun `formata com dois pontos para exibir`() {
        val formatted = CertificateFingerprint.format(CERT_A)
        assertEquals(95, formatted.length)
        assertEquals("AA:AA:AA", formatted.take(8))
        assertEquals(CERT_A, CertificateFingerprint.normalize(formatted))
    }
}
