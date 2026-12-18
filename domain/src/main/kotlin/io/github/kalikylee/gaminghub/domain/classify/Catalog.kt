package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.PortClassification

/**
 * Um jogo conhecido do catálogo de ports.
 *
 * Só vale como verificação quando o pacote **e** o certificado do app instalado
 * baterem com a entrada. Veja [verify].
 */
data class CatalogEntry(
    val id: String,
    val gameName: String,
    val packageName: String,
    /** Todos os certificados (SHA-256 normalizado) que assinam esse port. */
    val certificates: Set<String>,
    /** Sempre [PortClassification.OFFICIAL_PORT] ou [PortClassification.UNOFFICIAL_PORT]. */
    val classification: PortClassification,
    val developer: String?,
    /** Onde a afirmação pode ser conferida. Obrigatória para ports oficiais. */
    val sourceUrl: String?,
    val notes: String?,
)

/** Entrada como veio do arquivo, antes de qualquer validação. */
data class RawCatalogEntry(
    val id: String?,
    val gameName: String?,
    val packageName: String?,
    val certificateSha256: List<String>?,
    val classification: String?,
    val developer: String?,
    val sourceUrl: String?,
    val notes: String?,
)

sealed interface EntryCheck {
    data class Valid(val entry: CatalogEntry) : EntryCheck

    /** [reason] já vem em português, para aparecer em Ajustes. */
    data class Invalid(val reason: String) : EntryCheck
}

private val PACKAGE_NAME = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
private val ENTRY_ID = Regex("^[A-Za-z0-9._-]{1,60}$")
private val HTTPS_URL = Regex("^https://[A-Za-z0-9.-]+\\.[A-Za-z]{2,}(/\\S*)?$")

private const val MAX_NAME = 80
private const val MAX_URL = 300
private const val MAX_NOTES = 500

fun RawCatalogEntry.validate(): EntryCheck {
    fun invalid(reason: String) = EntryCheck.Invalid(reason)

    val cleanId = id?.trim().orEmpty()
    if (!ENTRY_ID.matches(cleanId)) return invalid("id ausente ou inválido (use letras, números, ponto, traço)")

    val name = gameName?.trim().orEmpty()
    if (name.isEmpty() || name.length > MAX_NAME) return invalid("gameName ausente ou longo demais")

    val pkg = packageName?.trim().orEmpty()
    if (!PACKAGE_NAME.matches(pkg)) return invalid("packageName inválido")

    val rawCerts = certificateSha256.orEmpty()
    if (rawCerts.isEmpty()) return invalid("falta o certificateSha256")
    val certs = rawCerts.map { CertificateFingerprint.normalize(it) }
    if (certs.any { it == null }) return invalid("certificateSha256 inválido (precisa ter 64 caracteres hexadecimais)")

    val kind = when (classification?.trim()?.uppercase()) {
        "OFFICIAL_PORT" -> PortClassification.OFFICIAL_PORT
        "UNOFFICIAL_PORT" -> PortClassification.UNOFFICIAL_PORT
        else -> return invalid("classification precisa ser OFFICIAL_PORT ou UNOFFICIAL_PORT")
    }

    // "https://" sozinho é o espaço em branco deixado pelo modelo copiado no app.
    val url = sourceUrl?.trim()?.takeIf { it.isNotEmpty() && it != "https://" }
    if (url != null && (url.length > MAX_URL || !HTTPS_URL.matches(url))) {
        return invalid("sourceUrl precisa ser um endereço https válido")
    }
    if (kind == PortClassification.OFFICIAL_PORT && url == null) {
        return invalid("port oficial precisa de sourceUrl, para a afirmação poder ser conferida")
    }

    val dev = developer?.trim()?.takeIf { it.isNotEmpty() }
    if (dev != null && dev.length > MAX_NAME) return invalid("developer longo demais")
    val note = notes?.trim()?.takeIf { it.isNotEmpty() }
    if (note != null && note.length > MAX_NOTES) return invalid("notes longo demais")

    return EntryCheck.Valid(
        CatalogEntry(
            id = cleanId,
            gameName = name,
            packageName = pkg,
            certificates = certs.filterNotNull().toSet(),
            classification = kind,
            developer = dev,
            sourceUrl = url,
            notes = note,
        ),
    )
}

/**
 * Catálogo já validado. Entradas repetidas ou conflitantes ficam de fora, com aviso.
 *
 * [version] é o número que quem cuida do catálogo aumenta a cada publicação. Ele impede que
 * uma cópia antiga (e legitimamente assinada) seja usada no lugar de uma mais nova.
 */
class PortCatalog private constructor(
    val entries: List<CatalogEntry>,
    /** Problemas encontrados ao ler o catálogo, em português. */
    val problems: List<String>,
    val version: Int,
    /** `false` quando o arquivo inteiro não pôde ser lido (formato ou versão desconhecidos). */
    val isReadable: Boolean,
) {
    private val byPackage: Map<String, List<CatalogEntry>> = entries.groupBy { it.packageName }

    val size: Int get() = entries.size
    val isEmpty: Boolean get() = entries.isEmpty()

    fun entriesFor(packageName: String): List<CatalogEntry> = byPackage[packageName].orEmpty()

    fun plusProblems(extra: List<String>): PortCatalog =
        if (extra.isEmpty()) this else PortCatalog(entries, problems + extra, version, isReadable)

    companion object {
        val EMPTY = PortCatalog(emptyList(), emptyList(), version = 0, isReadable = true)

        /** Arquivo ilegível: nenhum jogo será verificado por ele. */
        fun unreadable(problems: List<String>) =
            PortCatalog(emptyList(), problems, version = 0, isReadable = false)

        /**
         * A primeira entrada vence: um id repetido, ou o mesmo pacote com certificado
         * em comum, seria uma afirmação contraditória sobre o mesmo app.
         */
        fun of(candidates: List<CatalogEntry>, problems: List<String> = emptyList(), version: Int = 0): PortCatalog {
            val accepted = mutableListOf<CatalogEntry>()
            val allProblems = problems.toMutableList()
            for (candidate in candidates) {
                val sameId = accepted.firstOrNull { it.id == candidate.id }
                val conflict = accepted.firstOrNull {
                    it.packageName == candidate.packageName && it.certificates.any(candidate.certificates::contains)
                }
                when {
                    sameId != null -> allProblems += "Entrada \"${candidate.id}\" ignorada: id repetido."
                    conflict != null ->
                        allProblems += "Entrada \"${candidate.id}\" ignorada: repete o pacote e o certificado de \"${conflict.id}\"."
                    else -> accepted += candidate
                }
            }
            return PortCatalog(accepted, allProblems, version, isReadable = true)
        }
    }
}
