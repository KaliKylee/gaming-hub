package io.github.kalikylee.gaminghub.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Identidade do app: fundo quase preto azulado, violeta elétrico e ciano neon.
private val DarkColors = darkColorScheme(
    primary = Color(0xFFBBA8FF),
    onPrimary = Color(0xFF26105E),
    primaryContainer = Color(0xFF4A2FB5),
    onPrimaryContainer = Color(0xFFE8DFFF),
    secondary = Color(0xFF5CE1E6),
    onSecondary = Color(0xFF00373A),
    secondaryContainer = Color(0xFF12484C),
    onSecondaryContainer = Color(0xFFB4F6F9),
    tertiary = Color(0xFFFFC46B),
    onTertiary = Color(0xFF452B00),
    tertiaryContainer = Color(0xFF634000),
    onTertiaryContainer = Color(0xFFFFDDB0),
    background = Color(0xFF0E0F15),
    onBackground = Color(0xFFE5E3EE),
    surface = Color(0xFF0E0F15),
    onSurface = Color(0xFFE5E3EE),
    surfaceVariant = Color(0xFF2A2B37),
    onSurfaceVariant = Color(0xFFC3C2D2),
    surfaceContainerLowest = Color(0xFF090A0F),
    surfaceContainerLow = Color(0xFF15161E),
    surfaceContainer = Color(0xFF191A24),
    surfaceContainerHigh = Color(0xFF222330),
    surfaceContainerHighest = Color(0xFF2C2D3B),
    outline = Color(0xFF8D8C9C),
    outlineVariant = Color(0xFF42424F),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B3FD0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6DEFF),
    onPrimaryContainer = Color(0xFF1B0261),
    secondary = Color(0xFF00696E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBDF2F5),
    onSecondaryContainer = Color(0xFF002022),
    tertiary = Color(0xFF835400),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB0),
    onTertiaryContainer = Color(0xFF2A1800),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE4E1EF),
    onSurfaceVariant = Color(0xFF464654),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFEFECF5),
    surfaceContainerHigh = Color(0xFFE9E7EF),
    surfaceContainerHighest = Color(0xFFE4E1EA),
    outline = Color(0xFF777685),
    outlineVariant = Color(0xFFC7C5D5),
)

@Composable
fun GamingHubTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GamingHubTypography,
        shapes = GamingHubShapes,
        content = content,
    )
}
