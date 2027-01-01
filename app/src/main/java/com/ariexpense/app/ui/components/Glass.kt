package com.ariexpense.app.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/** True when the device can render real-time backdrop blur (RenderEffect, Android 12+). */
val supportsRealBlur: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private val ColorScheme.isDark: Boolean
    get() = background.luminance() < 0.5f

/**
 * Counts the sheets and dialogs currently open so the app root can frost itself behind them.
 * Sheets and dialogs live in their own windows, so they cannot sample the app content directly.
 */
@Stable
class GlassModalState {
    var openCount by mutableIntStateOf(0)
        private set

    fun opened() {
        openCount++
    }

    fun closed() {
        openCount = (openCount - 1).coerceAtLeast(0)
    }
}

val LocalGlassModalState = staticCompositionLocalOf<GlassModalState?> { null }

/** Frosts the app behind the calling sheet or dialog for as long as it is composed. */
@Composable
fun GlassModalEffect() {
    val modalState = LocalGlassModalState.current
    DisposableEffect(modalState) {
        modalState?.opened()
        onDispose { modalState?.closed() }
    }
}

/** Accent-tinted ambient light that gives translucent glass panels something to refract. */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val strength = when {
        cs.background == Color.Black -> 0.12f
        cs.isDark -> 0.24f
        else -> 0.26f
    }
    Canvas(modifier = modifier.background(cs.background)) {
        fun glow(color: Color, alpha: Float, x: Float, y: Float, radius: Float) {
            val center = Offset(size.width * x, size.height * y)
            val r = size.maxDimension * radius
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }
        glow(cs.primary, strength, x = 0.05f, y = 0.04f, radius = 0.48f)
        glow(cs.secondary, strength * 0.62f, x = 1.05f, y = 0.36f, radius = 0.44f)
        glow(cs.tertiary, strength * 0.42f, x = 0.02f, y = 0.78f, radius = 0.42f)
        glow(cs.primary, strength * 0.60f, x = 0.95f, y = 1.02f, radius = 0.42f)
    }
}

/** Specular hairline: bright along the top edge, fading towards the bottom. */
@Composable
fun glassBorder(width: Dp = 1.dp): BorderStroke {
    val cs = MaterialTheme.colorScheme
    return remember(cs, width) {
        val colors = if (cs.isDark) {
            listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.05f))
        } else {
            listOf(Color.White.copy(alpha = 0.95f), cs.outlineVariant.copy(alpha = 0.70f))
        }
        BorderStroke(width, Brush.verticalGradient(colors))
    }
}

/** Haze style for chrome that floats above scrolling content, such as pinned headers. */
@Composable
fun glassHazeStyle(): HazeStyle {
    val cs = MaterialTheme.colorScheme
    return remember(cs) {
        HazeStyle(
            backgroundColor = cs.background,
            tints = listOf(
                HazeTint(cs.surfaceContainer.copy(alpha = if (cs.isDark) 0.56f else 0.62f)),
                HazeTint(cs.primary.copy(alpha = 0.07f))
            ),
            blurRadius = 24.dp,
            noiseFactor = 0.05f,
            fallbackTint = HazeTint(cs.surfaceContainer.copy(alpha = 0.97f))
        )
    }
}

/** Translucent tint for the neutral surface roles, or null when [color] is not one of them. */
private fun ColorScheme.glassTintOrNull(color: Color): Color? {
    val alpha = when (color) {
        surfaceContainer -> if (isDark) 0.56f else 0.64f
        surfaceContainerLow, surfaceContainerLowest -> if (isDark) 0.48f else 0.60f
        surfaceContainerHigh -> 0.66f
        surfaceContainerHighest -> 0.84f
        else -> return null
    }
    return color.copy(alpha = alpha)
}

/**
 * In the dark scheme surfaceVariant and surfaceContainer share a value, so Material's lookup returns the
 * muted onSurfaceVariant for ordinary cards. Neutral glass always uses the full-contrast color.
 */
@Composable
private fun glassContentColorFor(color: Color): Color {
    val cs = MaterialTheme.colorScheme
    return if (cs.glassTintOrNull(color) != null) cs.onSurface else contentColorFor(color)
}

/**
 * Drop-in replacement for Material's Surface. Neutral container colors become frosted glass over
 * [GlassBackdrop]; accent, semantic and already translucent colors are drawn exactly as given.
 *
 * The backdrop is a smooth gradient, so a translucent fill looks identical to a blurred one here and
 * avoids running a blur pass for every row of a list. Real blur is reserved for the chrome and modals
 * that actually sit above content.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = glassContentColorFor(color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    val glassTint = MaterialTheme.colorScheme.glassTintOrNull(color)
    Surface(
        modifier = modifier,
        shape = shape,
        color = glassTint ?: color,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        // A shadow would show through a translucent fill as a dark smudge.
        shadowElevation = if (glassTint == null) shadowElevation else 0.dp,
        border = border ?: if (glassTint != null) glassBorder() else null,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    shape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassModalEffect()
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = shape,
        containerColor = containerColor.copy(alpha = if (supportsRealBlur) 0.86f else 0.98f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content
    )
}

@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape
) {
    GlassModalEffect()
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        // Dialogs can open above a sheet, which is not blurred, so they stay close to opaque.
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = if (supportsRealBlur) 0.94f else 0.99f
        )
    )
}

@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
        border = glassBorder(),
        content = content
    )
}
