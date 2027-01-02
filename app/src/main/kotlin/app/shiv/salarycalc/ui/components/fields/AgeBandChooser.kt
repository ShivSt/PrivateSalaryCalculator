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
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.ui.components.ChipChooser
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.theme.Spacing

/** Age-band chooser shared by the Salary and Income Tax tabs (#132). */
@Composable
fun AgeBandChooser(
    selected: AgeBand,
    onSelected: (AgeBand) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            stringResource(R.string.label_age_group),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.Sm))
        ChipChooser(
            options = AgeBand.entries,
            selected = selected,
            onSelected = onSelected,
            label = { it.displayLabel() },
        )
    }
}
