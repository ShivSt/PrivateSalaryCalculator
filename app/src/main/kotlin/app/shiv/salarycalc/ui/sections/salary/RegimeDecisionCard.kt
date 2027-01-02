// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.salary

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.SalaryResult
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.theme.Spacing

/**
 * Collapsible side-by-side New vs Old regime decision card (#214).
 *
 * Both results come from the same `CalculatorProjections.salaryInputs(state)` and
 * `SalaryCalculator.calculate` wiring as the Salary tab, so they match the tab figures
 * exactly for identical inputs.
 */
@Composable
fun RegimeDecisionCard(
    newResult: SalaryResult,
    oldResult: SalaryResult,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val inHandDiff = newResult.annualInHand - oldResult.annualInHand
    val taxDiff = newResult.incomeTax - oldResult.incomeTax

    SectionCard(
        title = stringResource(R.string.salary_regime_decision_title),
        modifier = modifier.testTag("regime_decision_card"),
    ) {
        val headline =
            when {
                inHandDiff > 0 -> {
                    stringResource(
                        R.string.salary_regime_decision_new_better,
                        formatInr(inHandDiff),
                    )
                }

                inHandDiff < 0 -> {
                    stringResource(
                        R.string.salary_regime_decision_old_better,
                        formatInr(-inHandDiff),
                    )
                }

                else -> {
                    stringResource(R.string.salary_regime_decision_same)
                }
            }
        Text(
            headline,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(Spacing.SmallGap))
        Text(
            stringResource(R.string.salary_regime_decision_caveat),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { expanded = !expanded }) {
            Text(
                stringResource(
                    if (expanded) {
                        R.string.salary_regime_decision_collapse
                    } else {
                        R.string.salary_regime_decision_expand
                    },
                ),
            )
        }
        if (expanded) {
            Column {
                RegimeColumn(
                    heading = stringResource(R.string.salary_regime_decision_new_heading),
                    result = newResult,
                )
                Spacer(Modifier.height(Spacing.MediumGap))
                RegimeColumn(
                    heading = stringResource(R.string.salary_regime_decision_old_heading),
                    result = oldResult,
                )
                Spacer(Modifier.height(Spacing.MediumGap))
                HorizontalDivider(
                    Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
                ResultRow(
                    stringResource(R.string.salary_regime_decision_diff_in_hand),
                    signedInrValue(inHandDiff),
                    emphasize = true,
                )
                ResultRow(
                    stringResource(R.string.salary_regime_decision_diff_tax),
                    signedInrValue(taxDiff),
                )
            }
        }
    }
}

@Composable
private fun RegimeColumn(
    heading: String,
    result: SalaryResult,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.RowVertical)) {
        Text(
            heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
    ResultRow(
        stringResource(R.string.salary_regime_decision_annual_in_hand),
        formatInr(result.annualInHand),
    )
    ResultRow(
        stringResource(R.string.salary_regime_decision_monthly_in_hand),
        formatInr(result.monthlyInHand),
    )
    ResultRow(
        stringResource(R.string.salary_regime_decision_income_tax),
        formatInr(result.incomeTax),
    )
}

@Composable
private fun signedInrValue(value: Double): String =
    when {
        value > 0 -> stringResource(R.string.value_positive, formatInr(value))
        value < 0 -> stringResource(R.string.value_negative, formatInr(-value))
        else -> formatInr(0.0)
    }
