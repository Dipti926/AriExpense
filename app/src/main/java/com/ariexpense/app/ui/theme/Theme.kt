package com.ariexpense.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeStyle(val label: String, val description: String) {
    SAGE_GREEN("Sage Green", "Obsidian & soft sage mint"),
    WARM_AMBER("Warm Amber", "Charcoal & warm sand gold"),
    DYNAMIC_WALLPAPER("Dynamic Color", "Adapts to your wallpaper (Android 12+)")
}

private val SageDarkScheme = darkColorScheme(
    primary = SagePrimary,
    onPrimary = SageOnPrimary,
    primaryContainer = SageContainer,
    onPrimaryContainer = SageBright,
    secondary = AmberPrimary,
    onSecondary = AmberOnPrimary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberBright,
    tertiary = CoralPrimary,
    onTertiary = CoralOnPrimary,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = CoralBright,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Color(0xFF0C0E0C),
    surfaceContainerLow = ObsidianContainerLow,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianContainerHigh,
    surfaceContainerHighest = ObsidianContainerHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = CoralPrimary,
    onError = CoralOnPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = CoralBright
)

private val AmberDarkScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = AmberOnPrimary,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberBright,
    secondary = SagePrimary,
    onSecondary = SageOnPrimary,
    secondaryContainer = SageContainer,
    onSecondaryContainer = SageBright,
    tertiary = CoralPrimary,
    onTertiary = CoralOnPrimary,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = CoralBright,
    background = CharcoalBg,
    onBackground = TextWarmPrimary,
    surface = CharcoalSurface,
    onSurface = TextWarmPrimary,
    surfaceVariant = CharcoalContainer,
    onSurfaceVariant = TextWarmSecondary,
    surfaceContainerLowest = Color(0xFF0E0C09),
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalContainer,
    surfaceContainerHigh = CharcoalContainerHigh,
    surfaceContainerHighest = Color(0xFF39342B),
    outline = CharcoalOutline,
    outlineVariant = Color(0xFF332E25),
    error = CoralPrimary,
    onError = CoralOnPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = CoralBright
)

@Composable
fun AriExpenseTheme(
    themeStyle: ThemeStyle = ThemeStyle.SAGE_GREEN,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when (themeStyle) {
        ThemeStyle.DYNAMIC_WALLPAPER -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context)
            } else {
                SageDarkScheme
            }
        }
        ThemeStyle.WARM_AMBER -> AmberDarkScheme
        ThemeStyle.SAGE_GREEN -> SageDarkScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.surfaceContainerLowest.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AriExpenseTypography,
        shapes = AriExpenseShapes,
        content = content
    )
}
