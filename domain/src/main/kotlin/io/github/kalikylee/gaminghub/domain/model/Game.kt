package io.github.kalikylee.gaminghub.domain.model

/** Como o jogo entrou na biblioteca. */
enum class Registration { AUTOMATIC, MANUAL }

/**
 * Procedência de um port. Só será "oficial" com base verificável (Fase 3),
 * nunca apenas pelo nome do pacote.
 */
enum class PortClassification { OFFICIAL_PORT, UNOFFICIAL_PORT, UNVERIFIED }

data class Game(
    val id: Long,
    val name: String,
    val coverUri: String?,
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
)
