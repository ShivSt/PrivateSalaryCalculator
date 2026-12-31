// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.ui.components.rememberHapticClick
import kotlin.math.roundToInt

/** Shared tab descriptor for both the floating and classic navigation bars (#265). */
internal data class NavTab(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
)

private val HighlightSize = 48.dp
private val ExpandedHeight = 72.dp
private val CompactHeight = 56.dp

/**
 * Floating navigation bar with **no rectangular backdrop** (#274): only a translucent
 * circular gray highlight glides behind the selected tab, so content stays visible on
 * every side in both expanded and compact states. Inspired by oinkoin's floating bar.
 */
@Composable
internal fun FloatingNavBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    compact: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    val barHeight by animateDpAsState(
        targetValue = if (compact) CompactHeight else ExpandedHeight,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "FloatingNavHeight",
    )
    // Keep the highlight centered on the 48dp icon circle in both states.
    val highlightY by animateDpAsState(
        targetValue = (barHeight - HighlightSize) / 2f - 8.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "FloatingNavHighlightY",
    )
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(barHeight)
                .testTag("floating_nav_bar"),
    ) {
        val itemWidth = maxWidth / tabs.size
        val highlightX by animateDpAsState(
            targetValue = itemWidth * selectedIndex + (itemWidth - HighlightSize) / 2f,
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "FloatingNavIndicator",
        )
        // Circular translucent highlight only — no bar Surface or backing box.
        Box(
            modifier =
                Modifier
                    .align(Alignment.CenterStart)
                    .offset {
                        IntOffset(
                            x = with(density) { highlightX.toPx().roundToInt() },
                            y = with(density) { highlightY.toPx().roundToInt() },
                        )
                    }.size(HighlightSize)
                    .clip(CircleShape)
                    .background(colors.copy(alpha = 0.10f))
                    .testTag("floating_nav_pill"),
        )
        Row(Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { index, tab ->
                val title = stringResource(tab.titleRes)
                val isSelected = selectedIndex == index
                val hapticSelect = rememberHapticClick { onSelect(index) }
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(barHeight)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                                contentDescription = title
                            }.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = hapticSelect,
                            ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(HighlightSize)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = colors.copy(alpha = 0.12f)),
                                    onClick = hapticSelect,
                                ).semantics { contentDescription = title },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = title,
                            tint = colors,
                        )
                    }
                    AnimatedVisibility(visible = !compact) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
