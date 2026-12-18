package io.github.kalikylee.gaminghub.domain.classify

import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSignatureTest {

    // Chave e assinatura abaixo foram geradas com `openssl`, só para este teste. Não valem para nada
    // fora dele. Provam que o app entende exatamente o que os scripts do Termux produzem.
    private val opensslPublicKey = """
        -----BEGIN PUBLIC KEY-----
        MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEAWbh1thM+yRoEeQ6tsyaJkd2zHGj
        y/u4pfFUO8WzVymhFs8hhOnlaVSDjDvPPSEkwqx3TXuswtA/3glSf67cww==
        -----END PUBLIC KEY-----
    """.trimIndent()
    private val opensslContent = "{\"schemaVersion\":1,\"catalogVersion\":3,\"entries\":[]}\n".toByteArray()
    private val opensslSignature =
        "MEUCIQCKel5Bu1qwfnpezGSHJ9LQCr7u6PhW3VacDlwIl7bITAIgJszZGInMA6AxiGtoP3auUg+JfMnVmmKapbypIseIL2E="

    private class TestKey(val pem: String, val sign: (ByteArray) -> String)

    private fun newKey(): TestKey {
        val pair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val pem = "-----BEGIN PUBLIC KEY-----\n" +
            Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(pair.public.encoded) +
            "\n-----END PUBLIC KEY-----\n"
        return TestKey(pem) { content ->
            val sig = Signature.getInstance("SHA256withECDSA").run {
                initSign(pair.private)
                update(content)
                sign()
            }
            Base64.getEncoder().encodeToString(sig)
        }
    }

    @Test
    fun `entende a assinatura gerada pelo openssl`() {
        assertTrue(CatalogSignature.isValid(opensslContent, opensslSignature, opensslPublicKey))
    }

    @Test
    fun `um byte alterado no catalogo invalida a assinatura`() {
        val tampered = opensslContent.copyOf().also { it[10] = (it[10] + 1).toByte() }
        assertFalse(CatalogSignature.isValid(tampered, opensslSignature, opensslPublicKey))
        assertFalse(CatalogSignature.isValid(opensslContent + " ".toByteArray(), opensslSignature, opensslPublicKey))
    }

    @Test
    fun `assinatura de outra chave nao vale`() {
        val key = newKey()
        val other = newKey()
        val content = "conteudo".toByteArray()

        assertTrue(CatalogSignature.isValid(content, key.sign(content), key.pem))
        assertFalse(CatalogSignature.isValid(content, key.sign(content), other.pem))
    }

    @Test
    fun `assinatura mal formada ou vazia nao vale`() {
        val key = newKey()
        val content = "x".toByteArray()

        assertFalse(CatalogSignature.isValid(content, "", key.pem))
        assertFalse(CatalogSignature.isValid(content, "isto nao e base64!!", key.pem))
        assertFalse(CatalogSignature.isValid(content, "AAAA", key.pem))
    }

    @Test
    fun `assinatura com quebras de linha e aceita`() {
        val key = newKey()
        val content = "x".toByteArray()
        val wrapped = key.sign(content).chunked(40).joinToString("\n") + "\n"

        assertTrue(CatalogSignature.isValid(content, wrapped, key.pem))
    }

    @Test
    fun `chave publica invalida e recusada`() {
        assertNull(CatalogSignature.parsePublicKey(""))
        assertNull(CatalogSignature.parsePublicKey("-----BEGIN PUBLIC KEY-----\nlixo\n-----END PUBLIC KEY-----"))
        assertFalse(CatalogSignature.isValid("x".toByteArray(), opensslSignature, "nada"))
    }

    @Test
    fun `chave RSA nao e aceita`() {
        val rsa = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val pem = "-----BEGIN PUBLIC KEY-----\n" + Base64.getEncoder().encodeToString(rsa.public.encoded) +
            "\n-----END PUBLIC KEY-----"

        assertNull(CatalogSignature.parsePublicKey(pem))
    }

    @Test
    fun `chave EC de outra curva nao e aceita`() {
        val p384 = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp384r1")) }.generateKeyPair()
        val pem = "-----BEGIN PUBLIC KEY-----\n" + Base64.getEncoder().encodeToString(p384.public.encoded) +
            "\n-----END PUBLIC KEY-----"

        assertNull(CatalogSignature.parsePublicKey(pem))
        assertNotNull(CatalogSignature.parsePublicKey(opensslPublicKey))
        assertEquals(true, CatalogSignature.parsePublicKey(opensslPublicKey) != null)
    }
}
