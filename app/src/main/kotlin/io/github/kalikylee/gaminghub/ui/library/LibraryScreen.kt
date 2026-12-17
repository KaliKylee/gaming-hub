package io.github.kalikylee.gaminghub.ui.library

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.ui.components.EmptyState
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold

@Composable
fun LibraryScreen(viewModel: LibraryViewModel = hiltViewModel()) {
    val games by viewModel.games.collectAsStateWithLifecycle()

    ScreenScaffold(title = stringResource(R.string.nav_library)) { padding ->
        val list = games ?: return@ScreenScaffold
        if (list.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_library,
                title = stringResource(R.string.library_empty_title),
                message = stringResource(R.string.library_empty_message),
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                items(list, key = { it.id }) { game ->
                    ListItem(headlineContent = { Text(game.name) })
                }
            }
        }
    }
}
