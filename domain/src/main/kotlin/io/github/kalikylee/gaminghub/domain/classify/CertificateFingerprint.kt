package io.github.kalikylee.gaminghub.domain.classify

import java.security.MessageDigest

/**
 * Impressão digital (SHA-256) do certificado que assinou um app.
 *
 * É o dado que o Android realmente garante: quem não tem a chave privada do
 * desenvolvedor não consegue produzir um APK com o mesmo certificado.
 * O nome do pacote, ao contrário, qualquer um pode copiar.
 */
object CertificateFingerprint {
    private const val HEX_LENGTH = 64

    /**
     * Aceita `AB:CD:...`, `ab cd ...` ou `abcd...` e devolve 64 caracteres hexadecimais
     * maiúsculos, sem separadores. Devolve `null` se o texto não for um SHA-256.
     */
    fun normalize(raw: String): String? {
        val hex = raw.filter { it != ':' && it != '-' && !it.isWhitespace() }.uppercase()
        return hex.takeIf { it.length == HEX_LENGTH && it.all { c -> c in '0'..'9' || c in 'A'..'F' } }
    }

    /** SHA-256 dos bytes do certificado, já no formato normalizado. */
    fun ofCertificate(encoded: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(encoded)
            .joinToString("") { "%02X".format(it) }

    /** `AB:CD:...`, no formato que o `keytool` mostra, para exibir e copiar. */
    fun format(normalized: String): String = normalized.chunked(2).joinToString(":")
}
