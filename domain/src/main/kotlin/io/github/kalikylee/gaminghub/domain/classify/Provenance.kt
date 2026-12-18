package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration

/**
 * Selo de procedência mostrado na biblioteca.
 *
 * Nesta fase ainda não existe catálogo de ports nem verificação de certificado,
 * então nenhum jogo pode ser marcado como oficial ou não oficial por verificação.
 * Os selos oficial/não oficial verificados chegam na Fase 3.
 */
enum class ProvenanceBadge { UNVERIFIED, MANUAL }

/** Motivos que o usuário pode consultar para entender o selo. */
enum class ProvenanceReason {
    ADDED_FROM_INSTALLED_APP,
    ADDED_BY_USER,
    NO_CATALOG_VERIFICATION_YET,
    USER_DECLARED_CLASSIFICATION,
}

data class Provenance(
    val badge: ProvenanceBadge,
    val reasons: List<ProvenanceReason>,
    /** O que o próprio usuário declarou; nunca é tratado como verificado. */
    val userClassification: PortClassification?,
)

fun provenanceOf(game: Game): Provenance {
    val badge = when (game.registration) {
        Registration.MANUAL -> ProvenanceBadge.MANUAL
        Registration.AUTOMATIC -> ProvenanceBadge.UNVERIFIED
    }
    val reasons = buildList {
        add(
            when (game.registration) {
                Registration.MANUAL -> ProvenanceReason.ADDED_BY_USER
                Registration.AUTOMATIC -> ProvenanceReason.ADDED_FROM_INSTALLED_APP
            },
        )
        add(ProvenanceReason.NO_CATALOG_VERIFICATION_YET)
        if (game.userClassification != null) add(ProvenanceReason.USER_DECLARED_CLASSIFICATION)
    }
    return Provenance(badge, reasons, game.userClassification)
}
