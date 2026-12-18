package io.github.kalikylee.gaminghub.domain.model

/** Como o jogo entrou na biblioteca. */
enum class Registration { AUTOMATIC, MANUAL }

/**
 * Procedência de um port informada pelo usuário. Uma classificação verificada de
 * verdade (com base em catálogo e certificado) só existe a partir da Fase 3 e
 * nunca depende só do nome do pacote.
 */
enum class PortClassification { OFFICIAL_PORT, UNOFFICIAL_PORT, UNVERIFIED }

data class Game(
    val id: Long,
    val name: String,
    /** Caminho relativo da capa no armazenamento privado do app (ex.: `covers/abc.jpg`). */
    val coverPath: String?,
    val developer: String?,
    val publisher: String?,
    val description: String?,
    val sourcePlatform: String?,
    val packageName: String?,
    val registration: Registration,
    /** Classificação escolhida pelo próprio usuário, exibida como "informada por você". */
    val userClassification: PortClassification?,
    val isFavorite: Boolean,
    val addedAtEpochMillis: Long,
    val categoryIds: Set<Long> = emptySet(),
)

data class Category(
    val id: Long,
    val name: String,
) {
    companion object {
        const val MAX_NAME = 30

        /** Nome sem espaços nas pontas, ou `null` se estiver vazio ou for longo demais. */
        fun cleanName(raw: String): String? =
            raw.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME }
    }
}

/** App instalado que tem ícone na tela inicial e, portanto, pode ser aberto. */
data class InstalledApp(
    val packageName: String,
    val label: String,
)
