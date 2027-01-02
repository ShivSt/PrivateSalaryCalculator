// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components.fields

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.theme.Spacing

/**
 * New/Old regime selector shared by the Salary tab, the Income Tax tab and both
 * Compare offers (#132).
 */
@Composable
fun RegimeSelector(
    selected: Regime,
    onSelected: (Regime) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    Column(modifier) {
        if (showLabel) {
            Text(
                stringResource(R.string.label_tax_regime),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.Sm))
        }
        SegmentedSelector(
            options = Regime.entries,
            selected = selected,
            onSelected = onSelected,
            label = { it.displayLabel() },
        )
    }
}
