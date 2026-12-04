package ru.codonaut.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.isSystemInDarkTheme
import ru.codonaut.app.data.local.preferences.AppThemeMode
import ru.codonaut.app.data.local.preferences.LessonTextSize

private fun codonautColorScheme(palette: CodonautPalette, darkTheme: Boolean) = if (darkTheme) {
    darkColorScheme(
        primary = palette.deepTeal,
        onPrimary = palette.onTeal,
        primaryContainer = palette.darkCocoa,
        onPrimaryContainer = palette.softCream,
        secondary = palette.purpleAccent,
        onSecondary = palette.onAmber,
        secondaryContainer = palette.darkCocoa,
        onSecondaryContainer = palette.softCream,
        tertiary = palette.amber,
        onTertiary = palette.onAmber,
        background = palette.warmMist,
        onBackground = palette.espressoBlack,
        surface = palette.cardSurface,
        onSurface = palette.espressoBlack,
        surfaceVariant = palette.darkCocoa,
        onSurfaceVariant = palette.softCream,
        outline = palette.outline,
        outlineVariant = palette.warmStone,
        error = palette.error,
        onError = palette.warmMist
    )
} else {
    lightColorScheme(
        primary = palette.deepTeal,
        onPrimary = palette.onTeal,
        primaryContainer = palette.darkCocoa,
        onPrimaryContainer = palette.softCream,
        secondary = palette.darkCocoa,
        onSecondary = palette.softCream,
        secondaryContainer = palette.warmStone,
        onSecondaryContainer = palette.espressoBlack,
        tertiary = palette.amber,
        onTertiary = palette.onAmber,
        background = palette.warmMist,
        onBackground = palette.espressoBlack,
        surface = palette.cardSurface,
        onSurface = palette.espressoBlack,
        surfaceVariant = palette.warmStone,
        onSurfaceVariant = palette.mochaGray,
        outline = palette.outline,
        outlineVariant = palette.warmStone,
        error = palette.error,
        onError = palette.onTeal
    )
}

@Composable
fun CodonautTheme(
    textSize: LessonTextSize = LessonTextSize.MEDIUM,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (darkTheme) DarkCodonautPalette else LightCodonautPalette
    CompositionLocalProvider(
        LocalAppTextScale provides textSize.factor,
        LocalCodonautPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = codonautColorScheme(palette, darkTheme),
            typography = CodonautTypography.scaledBy(textSize.factor),
            shapes = CodonautShapes,
            content = content
        )
    }
}
