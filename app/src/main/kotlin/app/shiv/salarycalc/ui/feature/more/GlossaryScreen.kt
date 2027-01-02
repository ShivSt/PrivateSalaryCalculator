// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.theme.Spacing

/** Categorized, opt-in Glossary on the More tab (#267). */
@Composable
internal fun GlossaryScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        for (section in glossarySections) {
            SectionCard {
                Text(
                    text = stringResource(section.category.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .semantics { heading() }
                            .testTag("glossary_category_${section.category.name}"),
                )
                Spacer(Modifier.height(Spacing.MediumGap))
                section.terms.forEachIndexed { index, term ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = Spacing.DividerVertical),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(term.termRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("glossary_term_${term.termRes}"),
                    )
                    Spacer(Modifier.height(Spacing.Xxs))
                    Text(
                        text = stringResource(term.definitionRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.MediumGap))
    }
}
