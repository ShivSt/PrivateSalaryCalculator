// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import app.shiv.salarycalc.ui.components.TopBarTooltipIconButton
import app.shiv.salarycalc.ui.theme.NavigationDimensions
import app.shiv.salarycalc.ui.theme.Spacing

/**
 * Large title banner that collapses smoothly to the compact bar as content scrolls down
 * and expands again when the scroll returns to the top (issues #84, #95).
 *
 * The title is drawn on the normal screen background (no primary-colored frame) and its
 * size is driven continuously by the scroll offset: it starts at twice the compact title
 * size and shrinks to the compact size instead of snapping between two layouts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberCollapsingTopBarBehavior(): TopAppBarScrollBehavior {
    val state = rememberTopAppBarState()
    return TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
}

private val CompactBarHeight = NavigationDimensions.CompactTopBarHeight
private val ExpandedBarHeight = NavigationDimensions.ExpandedTopBarHeight
private const val EXPANDED_TITLE_SCALE = 2f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollapsingTitleTopBar(
    title: String,
    showBack: Boolean,
    backLabel: String,
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    actions: @Composable RowScope.() -> Unit,
) {
    val density = LocalDensity.current
    val heightOffsetLimit = with(density) { (CompactBarHeight - ExpandedBarHeight).toPx() }
    // Keep the shared scroll behavior's limit in sync with the custom bar heights.
    SideEffect { scrollBehavior.state.heightOffsetLimit = heightOffsetLimit }
    val collapsedFraction =
        if (heightOffsetLimit == 0f) {
            0f
        } else {
            (scrollBehavior.state.heightOffset / heightOffsetLimit).coerceIn(0f, 1f)
        }
    val barHeight = lerp(ExpandedBarHeight, CompactBarHeight, collapsedFraction)
    val compactTitleSp = MaterialTheme.typography.titleLarge.fontSize.value
    val titleSp =
        compactTitleSp *
            (EXPANDED_TITLE_SCALE - collapsedFraction * (EXPANDED_TITLE_SCALE - 1f))
    val titleSize = titleSp.sp
    val titleLineHeight = (titleSp * 1.2f).sp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .padding(horizontal = Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack) {
                    TopBarTooltipIconButton(
                        tooltip = backLabel,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backLabel,
                        onClick = onBack,
                    )
                }
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = titleSize,
                            lineHeight = titleLineHeight,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .testTag("collapsing_title")
                            .weight(1f)
                            .padding(
                                start = if (showBack) Spacing.Zero else Spacing.Xl,
                                end = Spacing.Md,
                            ),
                )
                actions()
            }
        }
    }
}
