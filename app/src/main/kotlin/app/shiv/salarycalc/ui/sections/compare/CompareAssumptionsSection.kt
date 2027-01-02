// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.compare

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.ExpandableSectionCard
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.theme.Spacing

@Composable
fun CompareAssumptionsSection(assumptions: SalaryAssumptions) {
    val salaryCfg = TaxData.config(assumptions.financialYear).salary
    ExpandableSectionCard(
        title = stringResource(R.string.compare_assumptions_title),
        subtitle = stringResource(R.string.compare_assumptions_subtitle),
    ) {
        AssumptionRow(
            stringResource(R.string.label_financial_year),
            stringResource(R.string.fy_option_short, assumptions.financialYear.label),
        )
        AssumptionRow(
            stringResource(
                R.string.salary_pf_cap_label,
                formatInr(salaryCfg.pfWageCeiling),
            ),
            onOff(assumptions.pfCappedAt15k),
        )
        AssumptionRow(
            stringResource(R.string.salary_gratuity_label),
            onOff(assumptions.includeGratuity),
        )
        AssumptionRow(
            stringResource(R.string.professional_tax_annual_label),
            formatInr(assumptions.professionalTaxAnnual),
        )
        AssumptionRow(
            stringResource(R.string.label_pf_in_80c),
            onOff(assumptions.includeEmployeePfIn80C),
        )
        AssumptionRow(
            stringResource(R.string.label_age_group),
            assumptions.ageBand.displayLabel(),
        )
        Spacer(Modifier.height(Spacing.StandardGap))
        Text(
            stringResource(R.string.compare_assumptions_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AssumptionRow(
    label: String,
    value: String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.RowVertical),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun onOff(value: Boolean): String = stringResource(if (value) R.string.value_on else R.string.value_off)
