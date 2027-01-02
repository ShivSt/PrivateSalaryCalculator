// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.tax

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.TaxResult
import app.shiv.salarycalc.ui.components.CardShape
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.theme.Spacing

/** Tax breakup in either annual or monthly figures (#229); monthly values are annual / 12. */
@Composable
fun TaxRegimeDetailCard(
    r: TaxResult,
    monthlyView: Boolean = false,
) {
    val divisor = if (monthlyView) 12.0 else 1.0
    SectionCard(title = stringResource(R.string.tax_detail_title, r.regime.displayLabel())) {
        ResultRow(stringResource(R.string.row_gross_income), formatInr(r.grossIncome / divisor))
        if (r.nps80CCD2Applied > 0.0) {
            ResultRow(
                stringResource(R.string.row_nps_applied),
                formatInr(r.nps80CCD2Applied / divisor),
            )
        }
        if (r.section80CApplied > 0.0) {
            ResultRow(
                stringResource(R.string.row_80c_applied),
                formatInr(r.section80CApplied / divisor),
            )
        }
        ResultRow(
            stringResource(R.string.row_total_deductions),
            stringResource(R.string.value_negative, formatInr(r.totalDeductions / divisor)),
        )
        ResultRow(
            stringResource(R.string.row_taxable_income),
            formatInr(r.taxableIncome / divisor),
            emphasize = true,
        )
        HorizontalDivider(
            Modifier.padding(vertical = Spacing.Md),
            color = MaterialTheme.colorScheme.surfaceVariant,
        )
        ResultRow(
            stringResource(R.string.row_tax_before_rebate),
            formatInr(r.taxBeforeRebate / divisor),
        )
        if (r.rebate87A > 0) {
            ResultRow(
                stringResource(R.string.row_rebate_87a),
                stringResource(R.string.value_negative, formatInr(r.rebate87A / divisor)),
            )
        }
        if (r.surcharge > 0) {
            ResultRow(stringResource(R.string.row_surcharge), formatInr(r.surcharge / divisor))
        }
        ResultRow(stringResource(R.string.row_cess), formatInr(r.cess / divisor))
        HorizontalDivider(
            Modifier.padding(vertical = Spacing.Md),
            color = MaterialTheme.colorScheme.surfaceVariant,
        )
        ResultRow(
            stringResource(R.string.row_total_tax_annual),
            formatInr(r.totalTax / divisor),
            emphasize = true,
        )
        if (!monthlyView) {
            ResultRow(stringResource(R.string.row_per_month), formatInr(r.monthlyTax))
        }
        Spacer(Modifier.height(Spacing.SmallGap))
        Text(
            stringResource(R.string.tax_effective_rate, formatDecimal(r.effectiveRate, 2)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun TaxOtherRegimeLine(
    selected: TaxResult,
    other: TaxResult,
    monthlyView: Boolean = false,
) {
    val divisor = if (monthlyView) 12.0 else 1.0
    val diff = (other.totalTax - selected.totalTax) / divisor
    val verdict =
        when {
            diff > 0 -> stringResource(R.string.tax_other_more, formatInr(diff))
            diff < 0 -> stringResource(R.string.tax_other_less, formatInr(-diff))
            else -> stringResource(R.string.tax_other_same)
        }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
    ) {
        Column(Modifier.padding(Spacing.TilePadding)) {
            Text(
                stringResource(
                    R.string.tax_other_heading,
                    other.regime.displayLabel(),
                    formatInr(other.totalTax / divisor),
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(Spacing.Xxs))
            Text(
                stringResource(R.string.tax_other_body, verdict),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
