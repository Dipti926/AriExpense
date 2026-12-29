package com.ariexpense.app.ui.theme

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import com.ariexpense.app.data.settings.AnimationLevel
import com.ariexpense.app.data.settings.AppSettings

val LocalAppSettings = compositionLocalOf { AppSettings() }

@Immutable
class AriHapticController(
    private val enabled: Boolean,
    private val hapticFeedback: HapticFeedback,
    private val view: View
) {
    fun tick() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun tap() {
        if (!enabled) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun confirm() {
        if (!enabled) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun keypadPress() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
}

val LocalAriHaptics = compositionLocalOf<AriHapticController> {
    error("LocalAriHaptics not provided")
}

@Composable
fun rememberAriHapticController(enabled: Boolean): AriHapticController {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    return remember(enabled, haptics, view) {
        AriHapticController(enabled = enabled, hapticFeedback = haptics, view = view)
    }
}

fun AppSettings.floatSpringSpec(): AnimationSpec<Float> = when (animationLevel) {
    AnimationLevel.ALL -> spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow)
    AnimationLevel.REDUCED -> tween(durationMillis = 160)
    AnimationLevel.NONE -> snap()
}

fun AppSettings.transitionDurationMs(): Int = when (animationLevel) {
    AnimationLevel.ALL -> 280
    AnimationLevel.REDUCED -> 140
    AnimationLevel.NONE -> 0
}
