// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.ui.components.rememberHapticClick

/** Shared tab descriptor for both the floating and classic navigation bars (#265). */
internal data class NavTab(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
)

/**
 * Floating rounded navigation bar with a gliding selection pill (#265). Inspired by
 * Goodwy/RPhone's animated bottom bar and oinkoin's floating bar: labels fold away
 * into a compact icon-only bar while scrolling down, and the bar is hidden by the
 * caller while the keyboard is up.
 */
@Composable
internal fun FloatingNavBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    compact: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val itemWidth = maxWidth / tabs.size
        val pillOffset by animateDpAsState(
            targetValue = itemWidth * selectedIndex + 8.dp,
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "FloatingNavIndicator",
        )
        Surface(
            modifier = Modifier.testTag("floating_nav_bar"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
            tonalElevation = 0.dp,
            shadowElevation = 4.dp,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(if (compact) 56.dp else 72.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = pillOffset)
                            .width(itemWidth - 16.dp)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                            .testTag("floating_nav_pill"),
                )
                Row(Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { index, tab ->
                        val title = stringResource(tab.titleRes)
                        val isSelected = selectedIndex == index
                        val hapticSelect = rememberHapticClick { onSelect(index) }
                        val contentColor =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                                        onClick = hapticSelect,
                                    )
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                    },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = title,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AnimatedVisibility(visible = !compact) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
