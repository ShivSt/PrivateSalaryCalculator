// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.compare

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.OfferComparison
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.StatTile
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.theme.Spacing

@Composable
fun CompareResultsSection(
    comparison: OfferComparison,
    monthlyView: Boolean = false,
) {
    val a = comparison.offerA.result
    val b = comparison.offerB.result
    val diffAnnual = comparison.annualInHandDifference
    val diffMonthly = comparison.monthlyInHandDifference
    val diffTax = comparison.annualTaxDifference
    val verdict =
        when {
            diffAnnual > 0 -> {
                stringResource(
                    R.string.compare_verdict_b_more,
                    formatInr(diffAnnual),
                    formatInr(diffMonthly),
                )
            }

            diffAnnual < 0 -> {
                stringResource(
                    R.string.compare_verdict_a_more,
                    formatInr(-diffAnnual),
                    formatInr(-diffMonthly),
                )
            }

            else -> {
                stringResource(R.string.compare_verdict_same)
            }
        }
    val diffColor =
        when {
            diffAnnual > 0 -> LocalSalaryCalcColors.current.positive
            diffAnnual < 0 -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurface
        }
    SectionCard(title = stringResource(R.string.compare_side_by_side_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.ContentGap)) {
            StatTile(
                label = stringResource(R.string.compare_tile_a_monthly),
                value = formatInr(a.monthlyInHand),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.compare_tile_b_monthly),
                value = formatInr(b.monthlyInHand),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(Spacing.ContentGap))
        Text(
            verdict,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = diffColor,
        )
        Spacer(Modifier.height(Spacing.ContentGap))
        HorizontalDivider(
            Modifier.padding(vertical = Spacing.RowVertical),
            color = MaterialTheme.colorScheme.surfaceVariant,
        )
        ResultRow(
            stringResource(R.string.compare_row_a_annual),
            formatInr(a.annualInHand),
            emphasize = !monthlyView,
        )
        ResultRow(
            stringResource(R.string.compare_row_b_annual),
            formatInr(b.annualInHand),
            emphasize = !monthlyView,
        )
        ResultRow(
            stringResource(R.string.compare_row_a_tax),
            formatInr(a.incomeTax),
        )
        ResultRow(
            stringResource(R.string.compare_row_b_tax),
            formatInr(b.incomeTax),
        )
        HorizontalDivider(
            Modifier.padding(vertical = Spacing.Md),
            color = MaterialTheme.colorScheme.surfaceVariant,
        )
        ResultRow(
            stringResource(R.string.compare_row_a_monthly),
            formatInr(a.monthlyInHand),
            emphasize = monthlyView,
        )
        ResultRow(
            stringResource(R.string.compare_row_b_monthly),
            formatInr(b.monthlyInHand),
            emphasize = monthlyView,
        )
        ResultRow(
            stringResource(R.string.compare_row_a_monthly_tax),
            formatInr(a.incomeTax / 12.0),
        )
        ResultRow(
            stringResource(R.string.compare_row_b_monthly_tax),
            formatInr(b.incomeTax / 12.0),
        )
        HorizontalDivider(
            Modifier.padding(vertical = Spacing.Md),
            color = MaterialTheme.colorScheme.surfaceVariant,
        )
        ResultRow(
            stringResource(R.string.compare_row_monthly_diff),
            signedInr(diffMonthly),
            emphasize = true,
        )
        ResultRow(
            stringResource(R.string.compare_row_monthly_tax_diff),
            signedInr(diffTax / 12.0),
            emphasize = monthlyView,
        )
        ResultRow(
            stringResource(R.string.compare_row_annual_diff),
            signedInr(diffAnnual),
            emphasize = true,
            valueColor = diffColor,
        )
        ResultRow(
            stringResource(R.string.compare_row_tax_diff),
            signedInr(diffTax),
            emphasize = !monthlyView,
        )
        Spacer(Modifier.height(Spacing.StandardGap))
        Text(
            stringResource(R.string.compare_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun signedInr(value: Double): String =
    when {
        value > 0 -> stringResource(R.string.value_positive, formatInr(value))
        value < 0 -> stringResource(R.string.value_negative, formatInr(-value))
        else -> formatInr(0.0)
    }
