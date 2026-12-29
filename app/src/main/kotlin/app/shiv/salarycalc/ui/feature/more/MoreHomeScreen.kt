// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.CardShape

/** Categorized home for the More tab, rendered as a list or a 2-column square-card grid (#264, #266). */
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
                    Column {
                        for (entry in entries) {
                            MoreRow(entry = entry, onClick = { onOpenEntry(entry.route) })
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        MoreLayout.CARDS -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = modifier.testTag("more_cards_grid"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    Spacer(Modifier.height(10.dp))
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
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .padding(horizontal = 4.dp)
                .semantics { heading() }
                .testTag("more_category_${category.name}"),
    )
}

@Composable
private fun MoreRow(
    entry: MoreEntry,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("more_row_${entry.route.name}"),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 14.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(entry.route.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(entry.subtitleRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(entry.route.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}
