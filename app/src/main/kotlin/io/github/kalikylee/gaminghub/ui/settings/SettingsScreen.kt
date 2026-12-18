package io.github.kalikylee.gaminghub.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kalikylee.gaminghub.BuildConfig
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.classify.UpdateFailure
import io.github.kalikylee.gaminghub.domain.classify.UpdateResult
import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastResult.collectAsStateWithLifecycle()

    ScreenScaffold(title = stringResource(R.string.settings_title)) { padding ->
        val current = settings ?: return@ScreenScaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppearanceCard(current, viewModel::setThemeMode, viewModel::setDynamicColor)
            catalog?.let {
                CatalogCard(
                    ui = it,
                    updating = updating,
                    result = lastResult,
                    onUpdate = viewModel::refreshCatalog,
                    onAutoUpdate = viewModel::setAutoUpdateCatalog,
                )
            }
            AboutCard()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceCard(
    settings: AppSettings,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
) {
    SectionCard(stringResource(R.string.settings_appearance)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = mode == settings.themeMode,
                    onClick = { onThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                ) {
                    Text(
                        stringResource(
                            when (mode) {
                                ThemeMode.DARK -> R.string.theme_dark
                                ThemeMode.LIGHT -> R.string.theme_light
                                ThemeMode.SYSTEM -> R.string.theme_system
                            },
                        ),
                    )
                }
            }
        }

        // Cores do papel de parede existem a partir do Android 12.
        val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = settings.useDynamicColor,
                    enabled = supported,
                    role = Role.Switch,
                    onValueChange = onDynamicColor,
                ),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.dynamic_color_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    stringResource(
                        if (supported) R.string.dynamic_color_body else R.string.dynamic_color_unsupported,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.useDynamicColor && supported,
                onCheckedChange = null,
                enabled = supported,
            )
        }
    }
}

@Composable
private fun CatalogCard(
    ui: CatalogUi,
    updating: Boolean,
    result: UpdateResult?,
    onUpdate: () -> Unit,
    onAutoUpdate: (Boolean) -> Unit,
) {
    val catalog = ui.status.catalog
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    SectionCard(stringResource(R.string.catalog_title)) {
        Text(stringResource(R.string.catalog_version, catalog.version))
        Text(stringResource(R.string.catalog_entries, catalog.size))
        Text(
            ui.status.downloadedAtMillis?.let { stringResource(R.string.catalog_origin_downloaded, dateFormat.format(Date(it))) }
                ?: stringResource(R.string.catalog_origin_bundled),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            if (ui.lastCheckMillis > 0) {
                stringResource(R.string.catalog_last_check, dateFormat.format(Date(ui.lastCheckMillis)))
            } else {
                stringResource(R.string.catalog_never_checked)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (catalog.isEmpty) {
            Text(
                stringResource(R.string.catalog_empty_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onUpdate, enabled = ui.keyConfigured && !updating) {
                Text(stringResource(R.string.catalog_update_now))
            }
            if (updating) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
        }
        if (!ui.keyConfigured) {
            Text(
                stringResource(R.string.catalog_no_key),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        result?.let { Text(updateMessage(it), style = MaterialTheme.typography.bodyMedium) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = ui.autoUpdate,
                    enabled = ui.keyConfigured,
                    role = Role.Switch,
                    onValueChange = onAutoUpdate,
                ),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.catalog_auto_title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.catalog_auto_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = ui.autoUpdate && ui.keyConfigured, onCheckedChange = null, enabled = ui.keyConfigured)
        }

        Text(
            stringResource(R.string.catalog_privacy_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (catalog.problems.isNotEmpty()) {
            Text(
                stringResource(R.string.catalog_problems_title, catalog.problems.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
            )
            catalog.problems.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun updateMessage(result: UpdateResult): String = when (result) {
    is UpdateResult.Updated -> stringResource(R.string.catalog_result_updated, result.version, result.entries)
    is UpdateResult.AlreadyUpToDate -> stringResource(R.string.catalog_result_up_to_date, result.version)
    is UpdateResult.Failed -> stringResource(
        when (result.reason) {
            UpdateFailure.NO_KEY -> R.string.catalog_result_no_key
            UpdateFailure.ALREADY_RUNNING -> R.string.catalog_result_running
            UpdateFailure.DOWNLOAD_FAILED -> R.string.catalog_result_download
            UpdateFailure.BAD_SIGNATURE -> R.string.catalog_result_signature
            UpdateFailure.UNREADABLE_CATALOG -> R.string.catalog_result_unreadable
            UpdateFailure.OLDER_VERSION -> R.string.catalog_result_older
        },
    )
}

@Composable
private fun AboutCard() {
    SectionCard(stringResource(R.string.settings_about)) {
        Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
        Text(
            stringResource(
                if (BuildConfig.HAS_FIXED_KEY) R.string.about_fixed_key else R.string.about_temporary_key,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
