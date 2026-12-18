package io.github.kalikylee.gaminghub.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.classify.ProvenanceBadge
import io.github.kalikylee.gaminghub.domain.classify.ProvenanceReason
import io.github.kalikylee.gaminghub.domain.classify.provenanceOf
import io.github.kalikylee.gaminghub.domain.model.Game

/** Selo visual de procedência. A versão compacta cabe em cima da capa. */
@Composable
fun ProvenanceChip(badge: ProvenanceBadge, compact: Boolean, modifier: Modifier = Modifier) {
    val label = when (badge) {
        ProvenanceBadge.UNVERIFIED ->
            stringResource(if (compact) R.string.provenance_unverified_short else R.string.provenance_unverified_full)
        ProvenanceBadge.MANUAL ->
            stringResource(if (compact) R.string.provenance_manual_short else R.string.provenance_manual_full)
    }
    val container = when (badge) {
        ProvenanceBadge.UNVERIFIED -> MaterialTheme.colorScheme.tertiaryContainer
        ProvenanceBadge.MANUAL -> MaterialTheme.colorScheme.secondaryContainer
    }
    val content = when (badge) {
        ProvenanceBadge.UNVERIFIED -> MaterialTheme.colorScheme.onTertiaryContainer
        ProvenanceBadge.MANUAL -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = container,
        contentColor = content,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** Explica, com motivos, por que o jogo recebeu aquele selo. */
@Composable
fun ProvenanceDialog(game: Game, onDismiss: () -> Unit) {
    val provenance = provenanceOf(game)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.provenance_why)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProvenanceChip(provenance.badge, compact = false)
                provenance.reasons.forEach { reason ->
                    val text = when (reason) {
                        ProvenanceReason.ADDED_FROM_INSTALLED_APP -> stringResource(R.string.provenance_reason_installed)
                        ProvenanceReason.ADDED_BY_USER -> stringResource(R.string.provenance_reason_manual)
                        ProvenanceReason.NO_CATALOG_VERIFICATION_YET -> stringResource(R.string.provenance_reason_no_catalog)
                        ProvenanceReason.USER_DECLARED_CLASSIFICATION -> stringResource(
                            R.string.provenance_reason_user,
                            provenance.userClassification?.let { stringResource(it.labelRes()) }.orEmpty(),
                        )
                    }
                    Text(text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) }
        },
    )
}
