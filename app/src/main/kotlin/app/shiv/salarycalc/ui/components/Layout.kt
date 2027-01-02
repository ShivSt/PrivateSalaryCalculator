// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

/**
 * Bottom scroll-content spacer for the floating capsule (#274), analogous to Oinkoin's
 * `FloatingBarBodyInset`: content scrolls behind and around the capsule, but the last
 * row can still be scrolled clear of it. Zero for the classic navigation bar.
 */
internal val LocalBottomContentSpacer = staticCompositionLocalOf { Spacing.Zero }

/** Minimum available width (dp) at which calculator screens switch to a two-pane layout. */
const val TWO_PANE_MIN_WIDTH_DP = UiDimensions.TWO_PANE_MIN_WIDTH_DP

/** True when the available width is wide enough for side-by-side input and result panes. */
fun isTwoPaneLayout(availableWidthDp: Float): Boolean = availableWidthDp >= TWO_PANE_MIN_WIDTH_DP
