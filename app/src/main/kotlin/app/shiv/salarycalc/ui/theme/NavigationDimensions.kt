// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Coupled navigation-bar measurements kept together so the floating capsule,
 * classic bar and scroll-content inset stay in sync (#274, #290).
 */
object NavigationDimensions {
    val FloatingExpandedHeight: Dp = 72.dp
    val FloatingCompactHeight: Dp = 56.dp
    val FloatingHighlightInset: Dp = Spacing.Xs
    val FloatingRippleSize: Dp = 48.dp
    val FloatingHorizontalMargin: Dp = Spacing.Screen
    val FloatingBottomMargin: Dp = 28.dp
    val FloatingBottomContentInset: Dp = 88.dp
    val ClassicBarHeight: Dp = 80.dp
    val CompactTopBarHeight: Dp = 64.dp
    val ExpandedTopBarHeight: Dp = 104.dp
    val GlassBorderWidth: Dp = 0.5.dp
}
