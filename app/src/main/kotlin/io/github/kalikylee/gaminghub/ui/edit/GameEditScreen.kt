package io.github.kalikylee.gaminghub.ui.edit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.library.searchKey
import io.github.kalikylee.gaminghub.domain.model.Category
import io.github.kalikylee.gaminghub.domain.model.GameDraft
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.ui.components.AppIconImage
import io.github.kalikylee.gaminghub.ui.components.CoverImage
import io.github.kalikylee.gaminghub.ui.components.EmptyState
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold
import io.github.kalikylee.gaminghub.ui.components.labelRes
import io.github.kalikylee.gaminghub.ui.components.rememberAppLabel
import io.github.kalikylee.gaminghub.ui.library.InstalledAppRow

private val PLATFORM_SUGGESTIONS = listOf("PC", "PlayStation", "Xbox", "Nintendo", "Arcade", "Mobile")

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GameEditScreen(
    gameId: Long?,
    onClose: () -> Unit,
    viewModel: GameEditViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showAppSheet by rememberSaveable { mutableStateOf(false) }
    var showNewCategory by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(gameId) { viewModel.start(gameId) }
    LaunchedEffect(Unit) { viewModel.saved.collect { onClose() } }

    val coverFailed = stringResource(R.string.edit_cover_failed)
    val saveFailed = stringResource(R.string.edit_save_failed)
    val textTooLong = stringResource(R.string.edit_text_too_long)
    LaunchedEffect(state.message) {
        val text = when (state.message) {
            EditMessage.COVER_FAILED -> coverFailed
            EditMessage.SAVE_FAILED -> saveFailed
            EditMessage.TEXT_TOO_LONG -> textTooLong
            null -> return@LaunchedEffect
        }
        snackbar.showSnackbar(text)
        viewModel.clearMessage()
    }

    // O seletor de fotos do sistema não exige nenhuma permissão do app.
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onCoverPicked(uri)
    }

    ScreenScaffold(
        title = stringResource(if (state.isNew) R.string.edit_title_new else R.string.edit_title_edit),
        topLevel = false,
        onBack = onClose,
        snackbarHost = { SnackbarHost(snackbar) },
        actions = {
            TextButton(
                onClick = viewModel::save,
                enabled = !state.loading && !state.notFound && !state.saving && !state.importingCover,
            ) { Text(stringResource(R.string.action_save)) }
        },
    ) { padding ->
        when {
            state.loading -> Unit
            state.notFound -> EmptyState(
                icon = R.drawable.ic_info,
                title = stringResource(R.string.edit_not_found),
                message = "",
                modifier = Modifier.padding(padding),
                actions = {
                    TextButton(onClick = onClose) { Text(stringResource(R.string.action_close)) }
                },
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CoverSection(
                    state = state,
                    onPick = {
                        pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemove = viewModel::removeCover,
                )

                OutlinedTextField(
                    value = state.name,
                    onValueChange = { text -> viewModel.update { copy(name = text.take(GameDraft.MAX_NAME + 1), showNameError = false) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.edit_name)) },
                    singleLine = true,
                    isError = state.showNameError,
                    supportingText = {
                        if (state.showNameError) Text(stringResource(R.string.edit_name_required))
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                OutlinedTextField(
                    value = state.developer,
                    onValueChange = { text -> viewModel.update { copy(developer = text) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.edit_developer)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                OutlinedTextField(
                    value = state.publisher,
                    onValueChange = { text -> viewModel.update { copy(publisher = text) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.edit_publisher)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                OutlinedTextField(
                    value = state.sourcePlatform,
                    onValueChange = { text -> viewModel.update { copy(sourcePlatform = text) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.edit_platform)) },
                    supportingText = { Text(stringResource(R.string.edit_platform_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PLATFORM_SUGGESTIONS.forEach { suggestion ->
                        FilterChip(
                            selected = state.sourcePlatform.equals(suggestion, ignoreCase = true),
                            onClick = { viewModel.update { copy(sourcePlatform = suggestion) } },
                            label = { Text(suggestion) },
                        )
                    }
                }
                OutlinedTextField(
                    value = state.description,
                    onValueChange = { text -> viewModel.update { copy(description = text) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.edit_description)) },
                    minLines = 3,
                    maxLines = 8,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )

                AppSection(
                    packageName = state.packageName,
                    onChoose = {
                        viewModel.loadInstalledApps()
                        showAppSheet = true
                    },
                    onRemove = { viewModel.update { copy(packageName = null) } },
                )

                Text(stringResource(R.string.edit_class), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.userClassification == null,
                        onClick = { viewModel.update { copy(userClassification = null) } },
                        label = { Text(stringResource(R.string.class_none)) },
                    )
                    PortClassification.entries.forEach { option ->
                        FilterChip(
                            selected = state.userClassification == option,
                            onClick = { viewModel.update { copy(userClassification = option) } },
                            label = { Text(stringResource(option.labelRes())) },
                        )
                    }
                }
                Text(
                    stringResource(R.string.edit_class_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(stringResource(R.string.edit_categories), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = category.id in state.categoryIds,
                            onClick = { viewModel.toggleCategory(category.id) },
                            label = { Text(category.name) },
                        )
                    }
                    AssistChip(
                        onClick = { showNewCategory = true },
                        label = { Text(stringResource(R.string.edit_categories_new)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }
            }
        }
    }

    if (showAppSheet) {
        AppPickerSheet(
            viewModel = viewModel,
            onPick = { packageName ->
                viewModel.update { copy(packageName = packageName) }
                showAppSheet = false
            },
            onDismiss = { showAppSheet = false },
        )
    }
    if (showNewCategory) {
        NewCategoryDialog(
            onCreate = {
                viewModel.createCategory(it)
                showNewCategory = false
            },
            onDismiss = { showNewCategory = false },
        )
    }
}

@Composable
private fun CoverSection(state: EditUiState, onPick: () -> Unit, onRemove: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        CoverImage(
            coverPath = state.coverPath,
            packageName = state.packageName,
            name = state.name,
            modifier = Modifier
                .width(110.dp)
                .aspectRatio(3f / 4f)
                .clip(MaterialTheme.shapes.large),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.edit_cover), style = MaterialTheme.typography.titleMedium)
            if (state.importingCover) {
                CircularProgressIndicator(Modifier.size(28.dp))
            } else {
                OutlinedButton(onClick = onPick) {
                    Icon(painterResource(R.drawable.ic_image), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(if (state.coverPath == null) R.string.edit_cover_choose else R.string.edit_cover_change),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (state.coverPath != null) {
                    TextButton(onClick = onRemove) { Text(stringResource(R.string.edit_cover_remove)) }
                }
            }
        }
    }
}

@Composable
private fun AppSection(packageName: String?, onChoose: () -> Unit, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.edit_app), style = MaterialTheme.typography.titleMedium)
            if (packageName == null) {
                Text(
                    stringResource(R.string.edit_app_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIconImage(packageName, Modifier.size(44.dp))
                    Column {
                        Text(rememberAppLabel(packageName), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onChoose) {
                    Text(stringResource(if (packageName == null) R.string.edit_app_choose else R.string.edit_app_change))
                }
                if (packageName != null) {
                    TextButton(onClick = onRemove) { Text(stringResource(R.string.edit_app_remove)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppPickerSheet(
    viewModel: GameEditViewModel,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val apps by viewModel.installed.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.edit_app_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                placeholder = { Text(stringResource(R.string.installed_search_hint)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            )
            val list = apps
            if (list == null) {
                CircularProgressIndicator(Modifier.padding(24.dp).align(Alignment.CenterHorizontally))
            } else {
                val key = query.searchKey()
                val visible = if (key.isEmpty()) list else list.filter {
                    it.label.searchKey().contains(key) || it.packageName.contains(key)
                }
                LazyColumn(Modifier.fillMaxWidth()) {
                    items(visible, key = { it.packageName }) { app ->
                        InstalledAppRow(
                            app = app,
                            subtitle = app.packageName,
                            enabled = true,
                            onClick = { onPick(app.packageName) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewCategoryDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_categories_new)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(Category.MAX_NAME) },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.categories_new_hint)) },
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name) }, enabled = Category.cleanName(name) != null) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
