package io.github.kalikylee.gaminghub.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.library.searchKey
import io.github.kalikylee.gaminghub.domain.model.InstalledApp
import io.github.kalikylee.gaminghub.ui.components.AppIconImage
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold

@Composable
fun InstalledAppsScreen(
    onClose: () -> Unit,
    viewModel: InstalledAppsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.done.collect { onClose() } }

    ScreenScaffold(
        title = stringResource(R.string.installed_title),
        topLevel = false,
        onBack = onClose,
        bottomBar = {
            if (state.selected.isNotEmpty()) {
                Surface(Modifier.fillMaxWidth(), tonalElevation = 3.dp) {
                    Button(
                        onClick = viewModel::confirm,
                        enabled = !state.adding,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.installed_add_selected, state.selected.size))
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                stringResource(R.string.installed_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                placeholder = { Text(stringResource(R.string.installed_search_hint)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_clear))
                        }
                    }
                },
            )

            if (state.loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.installed_loading))
                    }
                }
            } else {
                val visible = remember(state.apps, query) {
                    val key = query.searchKey()
                    if (key.isEmpty()) state.apps
                    else state.apps.filter { it.label.searchKey().contains(key) || it.packageName.contains(key) }
                }
                if (visible.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.installed_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(visible, key = { it.packageName }) { app ->
                            val inLibrary = app.packageName in state.inLibrary
                            InstalledAppRow(
                                app = app,
                                subtitle = if (inLibrary) stringResource(R.string.installed_in_library) else app.packageName,
                                enabled = !inLibrary,
                                onClick = { viewModel.toggle(app.packageName) },
                            ) {
                                Checkbox(
                                    checked = inLibrary || app.packageName in state.selected,
                                    onCheckedChange = null,
                                    enabled = !inLibrary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Linha de app instalado, usada aqui e no seletor de app do formulário. */
@Composable
internal fun InstalledAppRow(
    app: InstalledApp,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconImage(app.packageName, Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text(
                app.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing()
    }
}
