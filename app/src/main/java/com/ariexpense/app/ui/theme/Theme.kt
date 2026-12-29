package com.ariexpense.app.ui.theme

import android.app.Activity
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.ariexpense.app.data.settings.AccentColorOption
import com.ariexpense.app.data.settings.AppSettings
import com.ariexpense.app.data.settings.ThemeMode
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils

enum class ThemeStyle(val label: String, val description: String) {
    SAGE_GREEN("Sage Green", "Obsidian & soft sage mint"),
    WARM_AMBER("Warm Amber", "Charcoal & warm sand gold"),
    DYNAMIC_WALLPAPER("Dynamic Color", "Adapts to your wallpaper (Android 12+)")
}

private fun buildDarkScheme(
    accent: AccentColorOption,
    amoled: Boolean
): ColorScheme {
    val primary = Color(accent.primaryHex)
    val bright = Color(accent.brightHex)
    val primaryContainer = Color(accent.containerDarkHex)
    val onPrimary = Color(accent.onPrimaryDarkHex)
    val secondary = if (accent == AccentColorOption.WARM_AMBER) SagePrimary else AmberPrimary
    val secondaryContainer = if (accent == AccentColorOption.WARM_AMBER) SageContainer else AmberContainer
    val onSecondary = if (accent == AccentColorOption.WARM_AMBER) SageOnPrimary else AmberOnPrimary
    val onSecondaryContainer = if (accent == AccentColorOption.WARM_AMBER) SageBright else AmberBright

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = bright,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = CoralPrimary,
        onTertiary = CoralOnPrimary,
        tertiaryContainer = CoralContainer,
        onTertiaryContainer = CoralBright,
        background = if (amoled) AmoledBg else ObsidianBg,
        onBackground = if (amoled) Color.White else TextPrimary,
        surface = if (amoled) AmoledSurface else ObsidianSurface,
        onSurface = if (amoled) Color.White else TextPrimary,
        surfaceVariant = if (amoled) AmoledContainer else ObsidianContainer,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = if (amoled) AmoledBg else ObsidianContainerLowest,
        surfaceContainerLow = if (amoled) AmoledContainerLow else ObsidianContainerLow,
        surfaceContainer = if (amoled) AmoledContainer else ObsidianContainer,
        surfaceContainerHigh = if (amoled) AmoledContainerHigh else ObsidianContainerHigh,
        surfaceContainerHighest = if (amoled) AmoledContainerHighest else ObsidianContainerHighest,
        outline = if (amoled) AmoledOutline else ObsidianOutline,
        outlineVariant = if (amoled) AmoledOutlineVariant else ObsidianOutlineVariant,
        error = CoralPrimary,
        onError = CoralOnPrimary,
        errorContainer = CoralContainer,
        onErrorContainer = CoralBright
    )
}

private fun buildLightScheme(accent: AccentColorOption): ColorScheme {
    val primary = Color(accent.primaryLightHex)
    val container = Color(accent.containerLightHex)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = LightTextPrimary,
        secondary = Color(0xFF705828),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFBE5B7),
        onSecondaryContainer = LightTextPrimary,
        tertiary = Color(0xFFAC334A),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFD9DF),
        onTertiaryContainer = Color(0xFF3E0012),
        background = LightBg,
        onBackground = LightTextPrimary,
        surface = LightSurface,
        onSurface = LightTextPrimary,
        surfaceVariant = LightContainerHigh,
        onSurfaceVariant = LightTextSecondary,
        surfaceContainerLowest = LightContainerLowest,
        surfaceContainerLow = LightContainerLow,
        surfaceContainer = LightContainer,
        surfaceContainerHigh = LightContainerHigh,
        surfaceContainerHighest = LightContainerHighest,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    )
}

@Composable
fun AriExpenseTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK, ThemeMode.PITCH_BLACK_AMOLED -> true
        ThemeMode.LIGHT -> false
    }
    val useAmoled = settings.themeMode == ThemeMode.PITCH_BLACK_AMOLED

    // Immediately keep global formatters synced with active DataStore settings
    CurrencyFormatter.activeConfig = CurrencyFormatConfig(
        currencyCode = settings.primaryCurrencyCode,
        numberFormatStyle = settings.numberFormatStyle
    )
    DateUtils.activeDateTimeConfig = DateTimeConfig(
        dateFormatStyle = settings.dateFormatStyle,
        clockFormat = settings.clockFormat,
        firstWeekday = settings.firstWeekday,
        isSystem24Hour = DateFormat.is24HourFormat(context)
    )

    val colorScheme = when {
        settings.materialYouEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (useAmoled) {
                dynamic.copy(
                    background = AmoledBg,
                    surface = AmoledSurface,
                    surfaceContainerLowest = AmoledBg,
                    surfaceContainerLow = AmoledContainerLow,
                    surfaceContainer = AmoledContainer,
                    surfaceContainerHigh = AmoledContainerHigh,
                    surfaceContainerHighest = AmoledContainerHighest
                )
            } else {
                dynamic
            }
        }
        useDark -> buildDarkScheme(settings.accentColor, amoled = useAmoled)
        else -> buildLightScheme(settings.accentColor)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val hapticsController = rememberAriHapticController(settings.hapticFeedbackEnabled)

    CompositionLocalProvider(
        LocalAppSettings provides settings,
        LocalAriHaptics provides hapticsController
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AriExpenseTypography,
            shapes = AriExpenseShapes,
            content = content
        )
    }
}
