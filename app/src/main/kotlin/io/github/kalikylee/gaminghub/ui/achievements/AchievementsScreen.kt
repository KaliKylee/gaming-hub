package io.github.kalikylee.gaminghub.ui.achievements

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.ui.components.EmptyState
import io.github.kalikylee.gaminghub.ui.components.ScreenScaffold

@Composable
fun AchievementsScreen() {
    ScreenScaffold(title = stringResource(R.string.nav_achievements)) { padding ->
        EmptyState(
            icon = R.drawable.ic_trophy,
            title = stringResource(R.string.under_construction),
            message = stringResource(R.string.achievements_coming),
            modifier = Modifier.padding(padding),
        )
    }
}
