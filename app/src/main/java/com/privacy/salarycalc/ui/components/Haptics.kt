package com.privacy.salarycalc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Wraps a click handler so buttons, tabs and option choosers give a subtle haptic tick
 * (issue #63). Compose routes this through the platform's View haptic feedback, which
 * needs no VIBRATE permission and adds no privacy-sensitive capability.
 */
@Composable
fun rememberHapticClick(onClick: () -> Unit): () -> Unit {
    val hapticFeedback = LocalHapticFeedback.current
    return remember(hapticFeedback, onClick) {
        {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        }
    }
}

/** Value-taking variant of [rememberHapticClick] for switches and other option callbacks. */
@Composable
fun <T> rememberHapticChange(onChange: (T) -> Unit): (T) -> Unit {
    val hapticFeedback = LocalHapticFeedback.current
    return remember(hapticFeedback, onChange) {
        { value ->
            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
            onChange(value)
        }
    }
}
