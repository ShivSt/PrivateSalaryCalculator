// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.CardShape
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

/** Categorized home for the More tab, rendered as grouped list cards or a 2-column grid (#264, #266, #269). */
@Composable
internal fun MoreHomeScreen(
    modifier: Modifier = Modifier,
    layout: MoreLayout,
    onOpenEntry: (MoreRoute) -> Unit,
) {
    when (layout) {
        MoreLayout.LIST -> {
            AdaptiveScreen(modifier = modifier.testTag("more_list_layout")) {
                for (category in MoreCategory.entries) {
                    val entries = moreEntries.filter { it.category == category }
                    if (entries.isEmpty()) continue
                    MoreCategoryHeading(category)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = CardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = UiDimensions.CardElevation),
                    ) {
                        Column {
                            entries.forEachIndexed { index, entry ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = Spacing.CardPadding),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                }
                                MoreListRow(entry = entry, onClick = { onOpenEntry(entry.route) })
                            }
                        }
                    }
                    // Reduce extra spacing between lists
                }
            }
        }

        MoreLayout.CARDS -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = modifier.testTag("more_cards_grid"),
                contentPadding = PaddingValues(Spacing.ScreenHorizontal),
                verticalArrangement = Arrangement.spacedBy(Spacing.ContentGap),
                horizontalArrangement = Arrangement.spacedBy(Spacing.ContentGap),
            ) {
                for (category in MoreCategory.entries) {
                    val entries = moreEntries.filter { it.category == category }
                    if (entries.isEmpty()) continue
                    item(span = { GridItemSpan(2) }, contentType = "category") {
                        MoreCategoryHeading(category)
                    }
                    items(entries, key = { it.route.name }, contentType = { "card" }) { entry ->
                        MoreCard(entry = entry, onClick = { onOpenEntry(entry.route) })
                    }
                }
                item(span = { GridItemSpan(2) }) {
                    Spacer(Modifier.height(Spacing.MediumGap))
                }
            }
        }
    }
}

@Composable
private fun MoreCategoryHeading(category: MoreCategory) {
    Text(
        text = stringResource(category.titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier
                .padding(horizontal = Spacing.Xs)
                .semantics { heading() }
                .testTag("more_category_${category.name}"),
    )
}

@Composable
private fun MoreIconBadge(icon: ImageVector) {
    Box(
        modifier =
            Modifier
                .size(UiDimensions.IconBadgeSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = UiDimensions.ICON_BADGE_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(UiDimensions.MediumIconSize),
        )
    }
}

@Composable
private fun MoreListRow(
    entry: MoreEntry,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("more_row_${entry.route.name}")
                .clickable(onClick = onClick)
                .padding(Spacing.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MoreIconBadge(entry.icon)
        Spacer(Modifier.width(Spacing.BadgeGap))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(entry.route.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(entry.subtitleRes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MoreCard(
    entry: MoreEntry,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier =
            Modifier
                .aspectRatio(1f)
                .testTag("more_row_${entry.route.name}"),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = UiDimensions.CardElevation),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(Spacing.TilePadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MoreIconBadge(entry.icon)
            Spacer(Modifier.height(Spacing.ContentGap))
            Text(
                text = stringResource(entry.route.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}
