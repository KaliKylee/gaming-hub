package io.github.kalikylee.gaminghub.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.library.SortOrder
import io.github.kalikylee.gaminghub.domain.model.Category
import io.github.kalikylee.gaminghub.ui.components.EmptyState
import io.github.kalikylee.gaminghub.ui.components.GameTile
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold
import io.github.kalikylee.gaminghub.ui.components.labelRes

@Composable
fun LibraryScreen(
    onOpenGame: (Long) -> Unit,
    onAddFromInstalled: () -> Unit,
    onAddManually: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val badges by viewModel.badges.collectAsStateWithLifecycle()
    // O texto da busca fica aqui (e não no ViewModel) para o campo não "pular" ao digitar.
    var query by rememberSaveable { mutableStateOf("") }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showCategories by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.setQuery(query) }

    ScreenScaffold(
        title = stringResource(R.string.nav_library),
        actions = {
            IconButton(onClick = { showSortMenu = true }) {
                Icon(painterResource(R.drawable.ic_sort), stringResource(R.string.library_sort))
            }
            SortMenu(
                expanded = showSortMenu,
                selected = state?.filter?.sort ?: SortOrder.NAME_ASC,
                onSelect = {
                    viewModel.setSort(it)
                    showSortMenu = false
                },
                onDismiss = { showSortMenu = false },
            )
            IconButton(onClick = { showCategories = true }) {
                Icon(painterResource(R.drawable.ic_label), stringResource(R.string.library_categories_manage))
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(R.string.action_add)) },
            )
        },
    ) { padding ->
        val ui = state ?: return@ScreenScaffold
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (ui.totalGames > 0) {
                SearchField(
                    query = query,
                    onChange = {
                        query = it
                        viewModel.setQuery(it)
                    },
                )
                FilterRow(
                    ui = ui,
                    onAll = viewModel::showAll,
                    onFavorites = viewModel::toggleFavoritesOnly,
                    onCategory = viewModel::toggleCategory,
                )
            }
            when {
                ui.totalGames == 0 -> EmptyState(
                    icon = R.drawable.ic_library,
                    title = stringResource(R.string.library_empty_title),
                    message = stringResource(R.string.library_empty_message),
                )
                ui.games.isEmpty() -> EmptyState(
                    icon = R.drawable.ic_search,
                    title = stringResource(R.string.library_no_results_title),
                    message = stringResource(R.string.library_no_results_message),
                    actions = {
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(onClick = {
                            query = ""
                            viewModel.clearFilters()
                        }) { Text(stringResource(R.string.library_clear_filters)) }
                    },
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    modifier = Modifier.fillMaxSize(),
                    // Espaço extra embaixo para o botão flutuante não cobrir o último jogo.
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ui.games, key = { it.id }) { game ->
                        GameTile(
                            game = game,
                            onClick = { onOpenGame(game.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(game) },
                            badge = badges[game.id],
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddGameSheet(
            onDismiss = { showAddSheet = false },
            onFromInstalled = {
                showAddSheet = false
                onAddFromInstalled()
            },
            onManually = {
                showAddSheet = false
                onAddManually()
            },
        )
    }
    if (showCategories) {
        ManageCategoriesDialog(
            categories = state?.categories.orEmpty(),
            onCreate = viewModel::createCategory,
            onDelete = viewModel::deleteCategory,
            onDismiss = { showCategories = false },
        )
    }
}

@Composable
private fun SortMenu(
    expanded: Boolean,
    selected: SortOrder,
    onSelect: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        SortOrder.entries.forEach { order ->
            DropdownMenuItem(
                text = { Text(stringResource(order.labelRes())) },
                onClick = { onSelect(order) },
                trailingIcon = {
                    if (order == selected) Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                },
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        placeholder = { Text(stringResource(R.string.library_search_hint)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_clear))
                }
            }
        },
    )
}

@Composable
private fun FilterRow(
    ui: LibraryUiState,
    onAll: () -> Unit,
    onFavorites: () -> Unit,
    onCategory: (Long) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = !ui.filter.favoritesOnly && ui.filter.categoryId == null,
                onClick = onAll,
                label = { Text(stringResource(R.string.library_filter_all)) },
            )
        }
        item {
            FilterChip(
                selected = ui.filter.favoritesOnly,
                onClick = onFavorites,
                label = { Text(stringResource(R.string.library_filter_favorites)) },
            )
        }
        items(ui.categories, key = { it.id }) { category ->
            FilterChip(
                selected = ui.filter.categoryId == category.id,
                onClick = { onCategory(category.id) },
                label = { Text(category.name) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGameSheet(
    onDismiss: () -> Unit,
    onFromInstalled: () -> Unit,
    onManually: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(bottom = 24.dp)) {
            Text(
                stringResource(R.string.add_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            AddOption(
                icon = R.drawable.ic_library,
                title = stringResource(R.string.add_from_installed),
                hint = stringResource(R.string.add_from_installed_hint),
                onClick = onFromInstalled,
            )
            AddOption(
                icon = R.drawable.ic_edit,
                title = stringResource(R.string.add_manually),
                hint = stringResource(R.string.add_manually_hint),
                onClick = onManually,
            )
        }
    }
}

@Composable
private fun AddOption(icon: Int, title: String, hint: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ManageCategoriesDialog(
    categories: List<Category>,
    onCreate: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Category?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.categories_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(Category.MAX_NAME) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.categories_new_hint)) },
                    )
                    IconButton(
                        enabled = Category.cleanName(newName) != null,
                        onClick = {
                            onCreate(newName)
                            newName = ""
                        },
                    ) {
                        Icon(painterResource(R.drawable.ic_add), stringResource(R.string.action_add))
                    }
                }
                if (categories.isEmpty()) {
                    Text(
                        stringResource(R.string.categories_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                categories.forEach { category ->
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(category.name, modifier = Modifier.weight(1f))
                        IconButton(onClick = { pendingDelete = category }) {
                            Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) }
        },
    )

    pendingDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.categories_delete_title, category.name)) },
            text = { Text(stringResource(R.string.categories_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(category.id)
                    pendingDelete = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}
