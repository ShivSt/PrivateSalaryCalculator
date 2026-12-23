// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Wraps a control in a Material 3 plain tooltip (long-press on touch, hover on pointer
 * devices) so icon-only actions explain themselves (issue #64).
 *
 * [positionProvider] decides where the tooltip opens relative to the control. The default
 * keeps it above; controls near the top edge of the window pass a below-anchored provider
 * instead (issue #97).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithTooltip(
    tooltip: String,
    modifier: Modifier = Modifier,
    positionProvider: PopupPositionProvider =
        TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = positionProvider,
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
        modifier = modifier,
    ) {
        content()
    }
}

/** Icon button with a tooltip and the shared haptic click feedback. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TooltipIconButton(
    tooltip: String,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    positionProvider: PopupPositionProvider =
        TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
) {
    val hapticClick = rememberHapticClick(onClick)
    WithTooltip(tooltip = tooltip, modifier = modifier, positionProvider = positionProvider) {
        IconButton(onClick = hapticClick) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}

/**
 * Icon button for a top app bar: the tooltip is anchored below the button so it stays
 * inside the window instead of being clipped above the status bar (issue #97).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarTooltipIconButton(
    tooltip: String,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TooltipIconButton(
        tooltip = tooltip,
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
    )
}
