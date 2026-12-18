package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration

/**
 * Selo mostrado em cada jogo.
 *
 * [OFFICIAL_PORT] e [UNOFFICIAL_PORT] só aparecem quando o jogo foi conferido com o
 * catálogo (pacote **e** certificado). Sem isso, o selo diz apenas de onde o jogo
 * veio: [UNVERIFIED] (adicionado a partir de um app instalado) ou [MANUAL].
 */
enum class ProvenanceBadge { OFFICIAL_PORT, UNOFFICIAL_PORT, UNVERIFIED, MANUAL }

/** Motivos que o usuário pode consultar para entender o selo. */
enum class ProvenanceReason {
    ADDED_FROM_INSTALLED_APP,
    ADDED_BY_USER,
    NOT_CHECKED,
    NO_APP_ASSOCIATED,
    APP_NOT_INSTALLED,
    CATALOG_EMPTY,
    NOT_IN_CATALOG,
    CATALOG_CERTIFICATE_UNREADABLE,
    CATALOG_CERTIFICATE_MISMATCH,
    CATALOG_MATCH,
    USER_DECLARED_CLASSIFICATION,
}

data class Provenance(
    val badge: ProvenanceBadge,
    val reasons: List<ProvenanceReason>,
    /** O que o próprio usuário declarou; nunca é tratado como verificado. */
    val userClassification: PortClassification?,
    /** Resultado completo da conferência, para mostrar detalhes técnicos. */
    val verification: Verification,
)

fun provenanceOf(game: Game, verification: Verification = Verification.NotChecked): Provenance {
    val registrationBadge = when (game.registration) {
        Registration.MANUAL -> ProvenanceBadge.MANUAL
        Registration.AUTOMATIC -> ProvenanceBadge.UNVERIFIED
    }
    val badge = when (verification) {
        is Verification.Matched -> when (verification.entry.classification) {
            PortClassification.OFFICIAL_PORT -> ProvenanceBadge.OFFICIAL_PORT
            PortClassification.UNOFFICIAL_PORT -> ProvenanceBadge.UNOFFICIAL_PORT
            PortClassification.UNVERIFIED -> ProvenanceBadge.UNVERIFIED
        }
        // Mesmo nome de pacote de um jogo do catálogo, mas outro certificado: sinal de alerta.
        is Verification.CertificateMismatch -> ProvenanceBadge.UNVERIFIED
        else -> registrationBadge
    }
    val reasons = buildList {
        add(
            when (game.registration) {
                Registration.MANUAL -> ProvenanceReason.ADDED_BY_USER
                Registration.AUTOMATIC -> ProvenanceReason.ADDED_FROM_INSTALLED_APP
            },
        )
        add(
            when (verification) {
                Verification.NotChecked -> ProvenanceReason.NOT_CHECKED
                Verification.NoApp -> ProvenanceReason.NO_APP_ASSOCIATED
                is Verification.NotInstalled -> ProvenanceReason.APP_NOT_INSTALLED
                is Verification.NotInCatalog ->
                    if (verification.catalogIsEmpty) ProvenanceReason.CATALOG_EMPTY else ProvenanceReason.NOT_IN_CATALOG
                is Verification.CertificateUnreadable -> ProvenanceReason.CATALOG_CERTIFICATE_UNREADABLE
                is Verification.CertificateMismatch -> ProvenanceReason.CATALOG_CERTIFICATE_MISMATCH
                is Verification.Matched -> ProvenanceReason.CATALOG_MATCH
            },
        )
        if (game.userClassification != null) add(ProvenanceReason.USER_DECLARED_CLASSIFICATION)
    }
    return Provenance(badge, reasons, game.userClassification, verification)
}
