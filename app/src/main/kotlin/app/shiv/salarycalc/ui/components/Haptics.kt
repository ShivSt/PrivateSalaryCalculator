// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Whether button and option taps should tick (issue #99). Defaults to on and is hoisted
 * from [app.shiv.salarycalc.settings.SettingsStore] in MainActivity.
 */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/**
 * Wraps a click handler so buttons, tabs and option choosers give a subtle haptic tick
 * (issue #63). Compose routes this through the platform's View haptic feedback, which
 * needs no VIBRATE permission and adds no privacy-sensitive capability.
 */
@Composable
fun rememberHapticClick(onClick: () -> Unit): () -> Unit {
    val hapticFeedback = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(hapticFeedback, enabled, onClick) {
        {
            if (enabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            onClick()
        }
    }
}

/** Value-taking variant of [rememberHapticClick] for switches and other option callbacks. */
@Composable
fun <T> rememberHapticChange(onChange: (T) -> Unit): (T) -> Unit {
    val hapticFeedback = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(hapticFeedback, enabled, onChange) {
        { value ->
            if (enabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            onChange(value)
        }
    }
}
