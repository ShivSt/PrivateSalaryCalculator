// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for padding and spacing across every UI element (#290).
 *
 * The scale follows a 4dp baseline; semantic aliases name the recurring roles so a
 * section heading, card edge or row gap can be tuned in one place instead of in
 * dozens of screens. Never use raw `.dp` literals outside `ui/theme/`.
 */
object Spacing {
    val Zero: Dp = 0.dp
    val Xxs: Dp = 2.dp
    val Xs: Dp = 4.dp
    val Sm: Dp = 6.dp
    val Md: Dp = 8.dp
    val Lg: Dp = 10.dp
    val Xl: Dp = 12.dp
    val Xxl: Dp = 14.dp
    val Screen: Dp = 16.dp
    val Card: Dp = 18.dp
    val Wide: Dp = 24.dp

    // Recurring roles shared by all screens, cards and rows.
    val ScreenHorizontal: Dp = Screen
    val ScreenHorizontalWide: Dp = Wide
    val ScreenVertical: Dp = Screen
    val ContentGap: Dp = Xl
    val CardPadding: Dp = Card
    val TilePadding: Dp = Screen
    val DividerVertical: Dp = Lg
    val RowVertical: Dp = Xs
    val SmallGap: Dp = Xs
    val StandardGap: Dp = Md
    val MediumGap: Dp = Lg
    val IconGap: Dp = Md
    val BadgeGap: Dp = Xl
    val TwoPaneGap: Dp = Wide
    val BottomBreathingRoom: Dp = Wide
}
