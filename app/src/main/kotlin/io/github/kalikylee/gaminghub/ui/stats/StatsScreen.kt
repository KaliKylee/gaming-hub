package io.github.kalikylee.gaminghub.ui.stats

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.ui.components.EmptyState
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold

@Composable
fun StatsScreen() {
    ScreenScaffold(title = stringResource(R.string.nav_stats)) { padding ->
        EmptyState(
            icon = R.drawable.ic_stats,
            title = stringResource(R.string.under_construction),
            message = stringResource(R.string.stats_coming),
            modifier = Modifier.padding(padding),
        )
    }
}
