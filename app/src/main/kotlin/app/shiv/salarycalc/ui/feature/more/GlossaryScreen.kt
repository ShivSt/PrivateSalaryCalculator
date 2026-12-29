// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.SectionCard

/** Glossary shell on the More tab (#264); categorized definitions are added in #267. */
@Composable
internal fun GlossaryScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.more_glossary_title)) {
            Text(
                stringResource(R.string.more_glossary_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
