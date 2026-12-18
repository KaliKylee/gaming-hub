package io.github.kalikylee.gaminghub.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.classify.provenanceOf
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.ui.components.GameCover
import io.github.kalikylee.gaminghub.ui.components.ProvenanceChip
import io.github.kalikylee.gaminghub.ui.components.ProvenanceDialog
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold
import io.github.kalikylee.gaminghub.ui.components.labelRes
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

@Composable
fun GameDetailScreen(
    gameId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: GameDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(gameId) { viewModel.setGame(gameId) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val current = state) {
        DetailUiState.Loading -> ScreenScaffold(title = "", topLevel = false, onBack = onBack) {}
        // Excluído (ou inexistente): não há o que mostrar, então volta.
        DetailUiState.Missing -> LaunchedEffect(Unit) { onBack() }
        is DetailUiState.Loaded -> DetailContent(current, viewModel, onBack, onEdit)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    state: DetailUiState.Loaded,
    viewModel: GameDetailViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
) {
    val game = state.game
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showWhy by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    val openFailed = stringResource(R.string.detail_open_failed)

    ScreenScaffold(
        title = game.name,
        topLevel = false,
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbar) },
        actions = {
            IconButton(onClick = { viewModel.toggleFavorite(game) }) {
                Icon(
                    painter = painterResource(if (game.isFavorite) R.drawable.ic_star else R.drawable.ic_star_border),
                    contentDescription = stringResource(if (game.isFavorite) R.string.favorite_remove else R.string.favorite_add),
                    tint = if (game.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onEdit(game.id) }) {
                Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.action_edit))
            }
            IconButton(onClick = { showDelete = true }) {
                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GameCover(
                game = game,
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .fillMaxWidth(0.6f)
                    .aspectRatio(3f / 4f)
                    .clip(MaterialTheme.shapes.large),
            )
            Text(
                game.name,
                style = MaterialTheme.typography.headlineMedium,
            )

            val provenance = provenanceOf(game)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProvenanceChip(provenance.badge, compact = false)
                TextButton(onClick = { showWhy = true }) {
                    Icon(painterResource(R.drawable.ic_info), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.provenance_why), modifier = Modifier.padding(start = 6.dp))
                }
            }
            game.userClassification?.let {
                Text(
                    stringResource(R.string.detail_user_class, stringResource(it.labelRes())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            LaunchButton(game, state.canLaunch) {
                if (!viewModel.launch(game)) scope.launch { snackbar.showSnackbar(openFailed) }
            }

            if (state.categories.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.categories.forEach { category ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                category.name,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            InfoCard(game)

            Text(
                stringResource(
                    R.string.detail_added,
                    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(game.addedAtEpochMillis)),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showWhy) ProvenanceDialog(game, onDismiss = { showWhy = false })
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.detail_delete_title, game.name)) },
            text = { Text(stringResource(R.string.detail_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    viewModel.delete(game)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun LaunchButton(game: Game, canLaunch: Boolean, onLaunch: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(onClick = onLaunch, enabled = canLaunch) {
            Icon(painterResource(R.drawable.ic_play), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.detail_open), modifier = Modifier.padding(start = 8.dp))
        }
        if (!canLaunch) {
            Text(
                stringResource(if (game.packageName == null) R.string.detail_no_app else R.string.detail_not_installed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoCard(game: Game) {
    val rows = listOfNotNull(
        game.developer?.let { stringResource(R.string.detail_developer) to it },
        game.publisher?.let { stringResource(R.string.detail_publisher) to it },
        game.sourcePlatform?.let { stringResource(R.string.detail_platform) to it },
        game.packageName?.let { stringResource(R.string.detail_package) to it },
    )
    if (rows.isEmpty() && game.description == null) return
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { (label, value) ->
                Column {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(value, style = MaterialTheme.typography.bodyLarge)
                }
            }
            game.description?.let {
                Column {
                    Text(
                        stringResource(R.string.detail_description),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
