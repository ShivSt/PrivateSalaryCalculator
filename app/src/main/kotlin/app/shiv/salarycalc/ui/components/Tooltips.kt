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

/**
 * Wraps a control in a Material 3 plain tooltip (long-press on touch, hover on pointer
 * devices) so icon-only actions explain themselves (issue #64).
 *
 * Set [showBelow] for controls at the top of the screen (e.g. top app bar actions) so the
 * tooltip opens below the anchor and stays on screen (issue #97).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithTooltip(
    tooltip: String,
    modifier: Modifier = Modifier,
    showBelow: Boolean = false,
    content: @Composable () -> Unit,
) {
    val anchorPosition =
        if (showBelow) TooltipAnchorPosition.Below else TooltipAnchorPosition.Above
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(anchorPosition),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
        modifier = modifier,
    ) {
        content()
    }
}

/** Icon button with a tooltip and the shared haptic click feedback. */
@Composable
fun TooltipIconButton(
    tooltip: String,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBelow: Boolean = false,
) {
    val hapticClick = rememberHapticClick(onClick)
    WithTooltip(tooltip = tooltip, modifier = modifier, showBelow = showBelow) {
        IconButton(onClick = hapticClick) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}
