package io.github.kalikylee.gaminghub.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.classify.ProvenanceBadge
import io.github.kalikylee.gaminghub.domain.model.Game
import io.github.kalikylee.gaminghub.domain.usecase.LibrarySummary
import io.github.kalikylee.gaminghub.ui.components.GameTile
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold

@Composable
fun HomeScreen(
    onOpenGame: (Long) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val badges by viewModel.badges.collectAsStateWithLifecycle()

    ScreenScaffold(title = stringResource(R.string.app_name)) { padding ->
        summary?.let {
            HomeContent(
                summary = it,
                badges = badges,
                onOpenGame = onOpenGame,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun HomeContent(
    summary: LibrarySummary,
    badges: Map<Long, ProvenanceBadge>,
    onOpenGame: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard(
                value = summary.totalGames.toString(),
                label = stringResource(R.string.home_total_games),
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = summary.favoriteGames.toString(),
                label = stringResource(R.string.home_favorites),
                modifier = Modifier.weight(1f),
            )
        }
        InfoCard(
            title = stringResource(R.string.home_playtime_title),
            body = stringResource(R.string.home_playtime_unavailable),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (summary.favorites.isNotEmpty()) {
            Shelf(stringResource(R.string.home_favorites_title), summary.favorites, badges, onOpenGame)
        }
        if (summary.recentlyAdded.isEmpty()) {
            InfoCard(
                title = stringResource(R.string.home_recent_title),
                body = stringResource(R.string.home_recent_empty),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        } else {
            Shelf(stringResource(R.string.home_recent_title), summary.recentlyAdded, badges, onOpenGame)
        }
    }
}

@Composable
private fun Shelf(
    title: String,
    games: List<Game>,
    badges: Map<Long, ProvenanceBadge>,
    onOpenGame: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(games, key = { it.id }) { game ->
                GameTile(
                    game = game,
                    onClick = { onOpenGame(game.id) },
                    modifier = Modifier.width(132.dp),
                    badge = badges[game.id],
                )
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(20.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
