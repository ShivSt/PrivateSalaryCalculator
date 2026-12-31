// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Bottom scroll-content spacer for the floating capsule (#274), analogous to Oinkoin's
 * `FloatingBarBodyInset`: content scrolls behind and around the capsule, but the last
 * row can still be scrolled clear of it. Zero for the classic navigation bar.
 */
internal val LocalBottomContentSpacer = staticCompositionLocalOf { 0.dp }

/** Minimum available width (dp) at which calculator screens switch to a two-pane layout. */
const val TWO_PANE_MIN_WIDTH_DP = 840f

/** True when the available width is wide enough for side-by-side input and result panes. */
fun isTwoPaneLayout(availableWidthDp: Float): Boolean = availableWidthDp >= TWO_PANE_MIN_WIDTH_DP
