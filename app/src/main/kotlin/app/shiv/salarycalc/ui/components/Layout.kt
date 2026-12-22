// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

/** Minimum available width (dp) at which calculator screens switch to a two-pane layout. */
const val TWO_PANE_MIN_WIDTH_DP = 840f

/** True when the available width is wide enough for side-by-side input and result panes. */
fun isTwoPaneLayout(availableWidthDp: Float): Boolean = availableWidthDp >= TWO_PANE_MIN_WIDTH_DP
