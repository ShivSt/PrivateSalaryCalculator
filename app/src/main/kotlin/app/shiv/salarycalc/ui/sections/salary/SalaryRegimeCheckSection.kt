// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.salary

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.theme.Spacing

@Composable
fun SalaryRegimeCheckSection(
    selectedRegime: Regime,
    selectedTax: Double,
    otherRegime: Regime,
    otherTax: Double,
) {
    val selectedName = selectedRegime.displayLabel()
    val otherDisplayName = otherRegime.displayLabel()
    val otherName =
        stringResource(
            if (otherRegime == Regime.NEW) {
                R.string.regime_new_lower
            } else {
                R.string.regime_old_lower
            },
        )
    val headline: String
    val detail: String
    when {
        otherTax < selectedTax -> {
            headline =
                stringResource(
                    R.string.salary_regime_save,
                    otherName,
                    formatInr(selectedTax - otherTax),
                )
            detail =
                stringResource(
                    R.string.salary_regime_switch_detail,
                    selectedName,
                    otherDisplayName,
                )
        }

        otherTax > selectedTax -> {
            headline = stringResource(R.string.salary_regime_cheaper)
            detail =
                stringResource(
                    R.string.salary_regime_cost_more,
                    otherName,
                    formatInr(otherTax - selectedTax),
                )
        }

        else -> {
            headline = stringResource(R.string.salary_regime_same)
            detail = stringResource(R.string.salary_regime_same_detail)
        }
    }
    val note =
        stringResource(
            if (selectedRegime == Regime.NEW) {
                R.string.salary_regime_note_new
            } else {
                R.string.salary_regime_note_old
            },
        )

    SectionCard(title = stringResource(R.string.salary_regime_check_title)) {
        ResultRow(
            stringResource(R.string.salary_regime_selected, selectedName),
            formatInr(selectedTax),
        )
        ResultRow(
            stringResource(R.string.salary_regime_comparison, otherDisplayName),
            formatInr(otherTax),
        )
        Spacer(Modifier.height(Spacing.Sm))
        Text(
            text = headline,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color =
                if (otherTax == selectedTax) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    LocalSalaryCalcColors.current.positive
                },
        )
        Spacer(Modifier.height(Spacing.Xxs))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.Sm))
        Text(
            text = note,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
