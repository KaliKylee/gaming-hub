package io.github.kalikylee.gaminghub

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import io.github.kalikylee.gaminghub.ui.navigation.GamingHubNavigation
import io.github.kalikylee.gaminghub.ui.theme.GamingHubTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            // Espera a preferência ser lida para não piscar com o tema errado.
            settings?.let { Root(it) }
        }
    }

    @Composable
    private fun Root(settings: AppSettings) {
        val darkTheme = when (settings.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
        // Os ícones das barras do sistema seguem o tema do app, não o do aparelho.
        DisposableEffect(darkTheme) {
            val barStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
            enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            onDispose { }
        }
        GamingHubTheme(darkTheme = darkTheme, dynamicColor = settings.useDynamicColor) {
            GamingHubNavigation()
        }
    }
}
