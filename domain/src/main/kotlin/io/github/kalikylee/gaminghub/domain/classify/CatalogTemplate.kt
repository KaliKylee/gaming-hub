package io.github.kalikylee.gaminghub.domain.classify

/**
 * Gera o modelo de uma entrada do catálogo a partir de um app instalado.
 *
 * Quem decide se o port é oficial ou não é a pessoa que cuida do catálogo, não o
 * app. Por isso `classification` sai com um texto que **não é válido de propósito**:
 * a entrada só passa a valer depois de alguém escolher.
 */
object CatalogTemplate {
    const val CLASSIFICATION_PLACEHOLDER = "ESCOLHA: OFFICIAL_PORT ou UNOFFICIAL_PORT"

    fun entryFor(gameName: String, identity: AppIdentity): String {
        val certs = identity.certificates.sorted().joinToString(",\n") {
            "    \"${escape(CertificateFingerprint.format(it))}\""
        }
        return buildString {
            appendLine("{")
            appendLine("  \"id\": \"${escape(identity.packageName)}\",")
            appendLine("  \"gameName\": \"${escape(gameName)}\",")
            appendLine("  \"packageName\": \"${escape(identity.packageName)}\",")
            appendLine("  \"certificateSha256\": [")
            if (certs.isNotEmpty()) appendLine(certs)
            appendLine("  ],")
            appendLine("  \"classification\": \"$CLASSIFICATION_PLACEHOLDER\",")
            appendLine("  \"developer\": \"\",")
            appendLine("  \"sourceUrl\": \"https://\",")
            appendLine("  \"notes\": \"\"")
            append("}")
        }
    }

    private fun escape(text: String): String = buildString {
        for (c in text) {
            when {
                c == '"' -> append("\\\"")
                c == '\\' -> append("\\\\")
                c == '\n' -> append("\\n")
                c == '\r' -> append("\\r")
                c == '\t' -> append("\\t")
                c < ' ' -> append("\\u%04x".format(c.code))
                else -> append(c)
            }
        }
    }
}
