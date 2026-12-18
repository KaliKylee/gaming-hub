package io.github.kalikylee.gaminghub.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.ExperimentalMaterial3AdaptiveNavigationSuiteApi
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.ui.achievements.AchievementsScreen
import io.github.kalikylee.gaminghub.ui.details.GameDetailScreen
import io.github.kalikylee.gaminghub.ui.edit.GameEditScreen
import io.github.kalikylee.gaminghub.ui.home.HomeScreen
import io.github.kalikylee.gaminghub.ui.library.InstalledAppsScreen
import io.github.kalikylee.gaminghub.ui.library.LibraryScreen
import io.github.kalikylee.gaminghub.ui.settings.SettingsScreen
import io.github.kalikylee.gaminghub.ui.stats.StatsScreen
import kotlinx.serialization.Serializable

// Telas principais (abas).
@Serializable data object HomeKey : NavKey
@Serializable data object LibraryKey : NavKey
@Serializable data object AchievementsKey : NavKey
@Serializable data object StatsKey : NavKey
@Serializable data object SettingsKey : NavKey

// Telas que abrem por cima das abas.
@Serializable data class GameDetailKey(val gameId: Long) : NavKey
@Serializable data class GameEditKey(val gameId: Long? = null) : NavKey
@Serializable data object InstalledAppsKey : NavKey

private enum class TopLevelDestination(
    val key: NavKey,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    HOME(HomeKey, R.string.nav_home, R.drawable.ic_home),
    LIBRARY(LibraryKey, R.string.nav_library, R.drawable.ic_library),
    ACHIEVEMENTS(AchievementsKey, R.string.nav_achievements, R.drawable.ic_trophy),
    STATS(StatsKey, R.string.nav_stats, R.drawable.ic_stats),
    SETTINGS(SettingsKey, R.string.nav_settings, R.drawable.ic_settings),
}

private val topLevelKeys: Set<NavKey> = TopLevelDestination.entries.map { it.key }.toSet()

/** Barra inferior em celulares e barra lateral em telas largas, automaticamente. */
@OptIn(ExperimentalMaterial3AdaptiveNavigationSuiteApi::class)
@Composable
fun GamingHubNavigation() {
    val backStack = rememberNavBackStack(HomeKey)
    val current = backStack.lastOrNull()

    fun select(key: NavKey) {
        if (backStack.lastOrNull() == key) return
        // O Início fica na base: "voltar" em qualquer aba leva até ele.
        while (backStack.size > 1) backStack.removeLastOrNull()
        if (key != HomeKey) backStack.add(key)
    }

    fun back() {
        backStack.removeLastOrNull()
    }

    // A barra some em telas de detalhe e formulário, que têm seu próprio botão de voltar.
    val suiteState = rememberNavigationSuiteScaffoldState()
    val showNavigation = current == null || current in topLevelKeys
    LaunchedEffect(showNavigation) {
        if (showNavigation) suiteState.show() else suiteState.hide()
    }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                item(
                    selected = current == destination.key,
                    onClick = { select(destination.key) },
                    icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                    label = {
                        Text(
                            stringResource(destination.label),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        },
        state = suiteState,
    ) {
        NavDisplay(
            backStack = backStack,
            onBack = { back() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<HomeKey> {
                    HomeScreen(onOpenGame = { backStack.add(GameDetailKey(it)) })
                }
                entry<LibraryKey> {
                    LibraryScreen(
                        onOpenGame = { backStack.add(GameDetailKey(it)) },
                        onAddFromInstalled = { backStack.add(InstalledAppsKey) },
                        onAddManually = { backStack.add(GameEditKey()) },
                    )
                }
                entry<AchievementsKey> { AchievementsScreen() }
                entry<StatsKey> { StatsScreen() }
                entry<SettingsKey> { SettingsScreen() }
                entry<GameDetailKey> { key ->
                    GameDetailScreen(
                        gameId = key.gameId,
                        onBack = { back() },
                        onEdit = { backStack.add(GameEditKey(it)) },
                    )
                }
                entry<GameEditKey> { key ->
                    GameEditScreen(gameId = key.gameId, onClose = { back() })
                }
                entry<InstalledAppsKey> {
                    InstalledAppsScreen(onClose = { back() })
                }
            },
        )
    }
}
