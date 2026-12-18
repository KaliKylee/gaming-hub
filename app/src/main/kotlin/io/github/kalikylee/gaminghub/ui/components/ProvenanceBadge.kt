package io.github.kalikylee.gaminghub.ui.components

import android.content.ClipData
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.classify.AppIdentity
import io.github.kalikylee.gaminghub.domain.classify.CatalogEntry
import io.github.kalikylee.gaminghub.domain.classify.CatalogTemplate
import io.github.kalikylee.gaminghub.domain.classify.CertificateFingerprint
import io.github.kalikylee.gaminghub.domain.classify.Provenance
import io.github.kalikylee.gaminghub.domain.classify.ProvenanceBadge
import io.github.kalikylee.gaminghub.domain.classify.ProvenanceReason
import io.github.kalikylee.gaminghub.domain.classify.Verification
import io.github.kalikylee.gaminghub.domain.classify.catalogEntry
import io.github.kalikylee.gaminghub.domain.classify.identity
import io.github.kalikylee.gaminghub.domain.model.Game
import kotlinx.coroutines.launch

private const val PLAY_STORE_INSTALLER = "com.android.vending"

/** Selo visual de procedência. A versão compacta cabe em cima da capa. */
@Composable
fun ProvenanceChip(badge: ProvenanceBadge, compact: Boolean, modifier: Modifier = Modifier) {
    val label = stringResource(
        when (badge) {
            ProvenanceBadge.OFFICIAL_PORT ->
                if (compact) R.string.provenance_official_short else R.string.provenance_official_full
            ProvenanceBadge.UNOFFICIAL_PORT ->
                if (compact) R.string.provenance_unofficial_short else R.string.provenance_unofficial_full
            ProvenanceBadge.UNVERIFIED ->
                if (compact) R.string.provenance_unverified_short else R.string.provenance_unverified_full
            ProvenanceBadge.MANUAL ->
                if (compact) R.string.provenance_manual_short else R.string.provenance_manual_full
        },
    )
    val scheme = MaterialTheme.colorScheme
    val container = when (badge) {
        ProvenanceBadge.OFFICIAL_PORT -> scheme.primaryContainer
        ProvenanceBadge.UNOFFICIAL_PORT -> scheme.surfaceVariant
        ProvenanceBadge.UNVERIFIED -> scheme.tertiaryContainer
        ProvenanceBadge.MANUAL -> scheme.secondaryContainer
    }
    val content = when (badge) {
        ProvenanceBadge.OFFICIAL_PORT -> scheme.onPrimaryContainer
        ProvenanceBadge.UNOFFICIAL_PORT -> scheme.onSurfaceVariant
        ProvenanceBadge.UNVERIFIED -> scheme.onTertiaryContainer
        ProvenanceBadge.MANUAL -> scheme.onSecondaryContainer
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

/** Explica, com motivos e detalhes técnicos, por que o jogo recebeu aquele selo. */
@Composable
fun ProvenanceDialog(game: Game, provenance: Provenance, onDismiss: () -> Unit) {
    val verification = provenance.verification
    val entry = verification.catalogEntry
    val identity = verification.identity

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.provenance_why)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProvenanceChip(provenance.badge, compact = false)

                provenance.reasons.forEach { reason ->
                    val warning = reason == ProvenanceReason.CATALOG_CERTIFICATE_MISMATCH
                    Text(
                        text = reasonText(reason, provenance, entry?.gameName.orEmpty()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (entry != null && verification is Verification.Matched) CatalogEntryInfo(entry)

                if (identity != null) {
                    HorizontalDivider()
                    TechnicalDetails(game.name, identity)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) }
        },
    )
}

@Composable
private fun reasonText(reason: ProvenanceReason, provenance: Provenance, entryName: String): String =
    when (reason) {
        ProvenanceReason.ADDED_FROM_INSTALLED_APP -> stringResource(R.string.provenance_reason_installed)
        ProvenanceReason.ADDED_BY_USER -> stringResource(R.string.provenance_reason_manual)
        ProvenanceReason.NOT_CHECKED -> stringResource(R.string.provenance_reason_not_checked)
        ProvenanceReason.NO_APP_ASSOCIATED -> stringResource(R.string.provenance_reason_no_app)
        ProvenanceReason.APP_NOT_INSTALLED -> stringResource(R.string.provenance_reason_not_installed)
        ProvenanceReason.CATALOG_EMPTY -> stringResource(R.string.provenance_reason_catalog_empty)
        ProvenanceReason.NOT_IN_CATALOG -> stringResource(R.string.provenance_reason_not_in_catalog)
        ProvenanceReason.CATALOG_CERTIFICATE_UNREADABLE -> stringResource(R.string.provenance_reason_cert_unreadable)
        ProvenanceReason.CATALOG_CERTIFICATE_MISMATCH ->
            stringResource(R.string.provenance_reason_cert_mismatch, entryName)
        ProvenanceReason.CATALOG_MATCH -> stringResource(R.string.provenance_reason_match, entryName)
        ProvenanceReason.USER_DECLARED_CLASSIFICATION -> stringResource(
            R.string.provenance_reason_user,
            provenance.userClassification?.let { stringResource(it.labelRes()) }.orEmpty(),
        )
    }

@Composable
private fun CatalogEntryInfo(entry: CatalogEntry) {
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.provenance_entry_title), style = MaterialTheme.typography.titleSmall)
        Text(entry.gameName, style = MaterialTheme.typography.bodyMedium)
        entry.developer?.let {
            Text(stringResource(R.string.provenance_entry_developer, it), style = MaterialTheme.typography.bodySmall)
        }
        entry.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        entry.sourceUrl?.let { url ->
            SelectionContainer {
                Text(stringResource(R.string.provenance_entry_source, url), style = MaterialTheme.typography.bodySmall)
            }
            // O endereço pode não abrir se não houver navegador; nesse caso nada acontece.
            TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                Text(stringResource(R.string.provenance_open_source))
            }
        }
    }
}

@Composable
private fun TechnicalDetails(gameName: String, identity: AppIdentity) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(R.string.copied)

    fun copy(label: String, text: String) {
        scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text)))
            // A partir do Android 13 o próprio sistema avisa que copiou.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val fingerprints = identity.certificates.sorted().map(CertificateFingerprint::format)
    val installer = when (val pkg = identity.installerPackage) {
        null -> stringResource(R.string.provenance_installer_unknown)
        PLAY_STORE_INSTALLER -> stringResource(R.string.provenance_installer_play)
        else -> stringResource(R.string.provenance_installer_other, pkg)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.provenance_tech_title), style = MaterialTheme.typography.titleSmall)

        Text(stringResource(R.string.provenance_cert_label), style = MaterialTheme.typography.labelMedium)
        if (fingerprints.isEmpty()) {
            Text(stringResource(R.string.provenance_cert_unavailable), style = MaterialTheme.typography.bodySmall)
        } else {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    fingerprints.forEach {
                        Text(it, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }
            }
        }

        Text(stringResource(R.string.provenance_installer_label), style = MaterialTheme.typography.labelMedium)
        Text(installer, style = MaterialTheme.typography.bodySmall)
        Text(
            stringResource(R.string.provenance_installer_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (fingerprints.isNotEmpty()) {
            OutlinedButton(
                onClick = { copy("SHA-256", fingerprints.joinToString("\n")) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.provenance_copy_cert)) }
            OutlinedButton(
                onClick = { copy("catalog.json", CatalogTemplate.entryFor(gameName, identity)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.provenance_copy_entry)) }
            Text(
                stringResource(R.string.provenance_curator_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
