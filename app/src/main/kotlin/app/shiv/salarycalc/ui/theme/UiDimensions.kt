// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared non-spacing UI measurements and proportions (#290). */
object UiDimensions {
    val CardCornerRadius: Dp = 22.dp
    val TileCornerRadius: Dp = 20.dp
    val CardShape = RoundedCornerShape(CardCornerRadius)
    val TileShape = RoundedCornerShape(TileCornerRadius)
    val CardElevation: Dp = 1.dp

    val SmallIconSize: Dp = 18.dp
    val MediumIconSize: Dp = 20.dp
    val IconBadgeSize: Dp = 36.dp

    val MaxPhoneContentWidth: Dp = 640.dp
    val MaxTwoPaneContentWidth: Dp = 1200.dp
    const val TWO_PANE_MIN_WIDTH_DP: Float = 840f

    const val LARGE_FONT_SCALE_THRESHOLD: Float = 1.5f
    const val RESULT_VALUE_MAX_WIDTH_FRACTION: Float = 0.55f
    const val ICON_BADGE_ALPHA: Float = 0.12f
    const val GLASS_BORDER_ALPHA: Float = 0.12f
}
