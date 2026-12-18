package io.github.kalikylee.gaminghub.domain.classify

import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Confere se um catálogo baixado foi mesmo assinado por quem cuida dele.
 *
 * Usa ECDSA com a curva P-256 e SHA-256, o formato que o `openssl dgst -sha256 -sign` produz.
 * A chave **privada** nunca entra no app nem no repositório: o app só guarda a pública.
 */
object CatalogSignature {

    /**
     * `true` somente se [signatureBase64] (assinatura em Base64) é válida para exatamente
     * estes bytes. Qualquer problema (chave ruim, assinatura mal formada, conteúdo alterado)
     * resulta em `false`.
     */
    fun isValid(content: ByteArray, signatureBase64: String, publicKeyPem: String): Boolean {
        val key = parsePublicKey(publicKeyPem) ?: return false
        val signature = try {
            Base64.getMimeDecoder().decode(signatureBase64.trim())
        } catch (e: IllegalArgumentException) {
            return false
        }
        return try {
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(key)
                update(content)
                verify(signature)
            }
        } catch (e: GeneralSecurityException) {
            false
        }
    }

    /** Aceita só chave pública EC P-256 em PEM (`-----BEGIN PUBLIC KEY-----`). */
    fun parsePublicKey(pem: String): PublicKey? {
        val body = pem.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("-----") }
            .joinToString("")
        if (body.isEmpty()) return null
        return try {
            val der = Base64.getDecoder().decode(body)
            val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(der))
            key.takeIf { (it as? ECPublicKey)?.params?.curve?.field?.fieldSize == 256 }
        } catch (e: IllegalArgumentException) {
            null
        } catch (e: GeneralSecurityException) {
            null
        }
    }
}
