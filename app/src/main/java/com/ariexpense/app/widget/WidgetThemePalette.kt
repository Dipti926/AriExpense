package com.ariexpense.app.widget

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.unit.ColorProvider
import com.ariexpense.app.data.settings.AppSettings
import com.ariexpense.app.data.settings.WidgetTheme

data class WidgetColors(
    val background: ColorProvider,
    val cardSurface: ColorProvider,
    val primary: ColorProvider,
    val onSurface: ColorProvider,
    val onSurfaceVariant: ColorProvider,
    val positive: ColorProvider,
    val negative: ColorProvider
)

object WidgetThemePalette {
    fun resolve(context: Context, settings: AppSettings): WidgetColors {
        val accentDark = Color(settings.accentColor.primaryHex)
        val accentLight = Color(settings.accentColor.primaryLightHex)
        val positiveDark = Color(0xFFA7D8A4)
        val positiveLight = Color(0xFF2B6E2E)
        val negativeDark = Color(0xFFF26E84)
        val negativeLight = Color(0xFFB3261E)

        return when (settings.widgetTheme) {
            WidgetTheme.SYSTEM -> WidgetColors(
                background = DayNightColorProvider(Color(0xFFF6F7FA), Color(0xFF0D0F14)),
                cardSurface = DayNightColorProvider(Color(0xFFFFFFFF), Color(0xFF181B22)),
                primary = DayNightColorProvider(accentLight, accentDark),
                onSurface = DayNightColorProvider(Color(0xFF14181F), Color(0xFFF0F2F7)),
                onSurfaceVariant = DayNightColorProvider(Color(0xFF5D6575), Color(0xFFA3AAB8)),
                positive = DayNightColorProvider(positiveLight, positiveDark),
                negative = DayNightColorProvider(negativeLight, negativeDark)
            )
            WidgetTheme.DARK -> WidgetColors(
                background = ColorProvider(Color(0xFF0D0F14)),
                cardSurface = ColorProvider(Color(0xFF181B22)),
                primary = ColorProvider(accentDark),
                onSurface = ColorProvider(Color(0xFFF0F2F7)),
                onSurfaceVariant = ColorProvider(Color(0xFFA3AAB8)),
                positive = ColorProvider(positiveDark),
                negative = ColorProvider(negativeDark)
            )
            WidgetTheme.LIGHT -> WidgetColors(
                background = ColorProvider(Color(0xFFF6F7FA)),
                cardSurface = ColorProvider(Color(0xFFFFFFFF)),
                primary = ColorProvider(accentLight),
                onSurface = ColorProvider(Color(0xFF14181F)),
                onSurfaceVariant = ColorProvider(Color(0xFF5D6575)),
                positive = ColorProvider(positiveLight),
                negative = ColorProvider(negativeLight)
            )
            WidgetTheme.AMOLED -> WidgetColors(
                background = ColorProvider(Color(0xFF000000)),
                cardSurface = ColorProvider(Color(0xFF0F1218)),
                primary = ColorProvider(accentDark),
                onSurface = ColorProvider(Color(0xFFFFFFFF)),
                onSurfaceVariant = ColorProvider(Color(0xFF9AA1AE)),
                positive = ColorProvider(positiveDark),
                negative = ColorProvider(negativeDark)
            )
            WidgetTheme.MATERIAL_YOU -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val light = dynamicLightColorScheme(context)
                    val dark = dynamicDarkColorScheme(context)
                    WidgetColors(
                        background = DayNightColorProvider(light.surface, dark.surface),
                        cardSurface = DayNightColorProvider(light.surfaceContainerHigh, dark.surfaceContainerHigh),
                        primary = DayNightColorProvider(light.primary, dark.primary),
                        onSurface = DayNightColorProvider(light.onSurface, dark.onSurface),
                        onSurfaceVariant = DayNightColorProvider(light.onSurfaceVariant, dark.onSurfaceVariant),
                        positive = DayNightColorProvider(positiveLight, positiveDark),
                        negative = DayNightColorProvider(light.error, dark.error)
                    )
                } else {
                    WidgetColors(
                        background = DayNightColorProvider(Color(0xFFF6F7FA), Color(0xFF0D0F14)),
                        cardSurface = DayNightColorProvider(Color(0xFFFFFFFF), Color(0xFF181B22)),
                        primary = DayNightColorProvider(accentLight, accentDark),
                        onSurface = DayNightColorProvider(Color(0xFF14181F), Color(0xFFF0F2F7)),
                        onSurfaceVariant = DayNightColorProvider(Color(0xFF5D6575), Color(0xFFA3AAB8)),
                        positive = DayNightColorProvider(positiveLight, positiveDark),
                        negative = DayNightColorProvider(negativeLight, negativeDark)
                    )
                }
            }
        }
    }
}
