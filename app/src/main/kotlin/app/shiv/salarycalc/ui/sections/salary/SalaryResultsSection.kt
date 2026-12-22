// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.salary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.buildSalarySummary
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.components.StatTile
import app.shiv.salarycalc.ui.components.SummaryActions
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors

@Composable
fun SalaryResultsSection(state: CalculatorState) {
    val inputs = CalculatorProjections.salaryInputs(state)
    val result = remember(inputs) { SalaryCalculator.calculate(inputs) }
    val otherRegime = if (state.regime == Regime.NEW) Regime.OLD else Regime.NEW
    val otherResult = remember(inputs) { SalaryCalculator.calculate(inputs.copy(regime = otherRegime)) }
    val hasCtc = inputs.annualCtc > 0
    val context = LocalContext.current
    val summary = remember(context, inputs, result) { buildSalarySummary(context, inputs, result) }
    val moneyColors = LocalSalaryCalcColors.current
    var monthlyView by rememberSaveable { mutableStateOf(false) }
    val periodDivisor = if (monthlyView) 12.0 else 1.0
    val periodLabel =
        stringResource(
            if (monthlyView) R.string.period_monthly else R.string.period_annual,
        )
    if (hasCtc) {
        if (result.structureClamped) {
            // Basic + HRA don't fit in the cash gross: block the breakdown instead of
            // showing an invalid structure with a negative special allowance.
            SectionCard(title = stringResource(R.string.salary_structure_clamped_title)) {
                Text(
                    stringResource(R.string.salary_structure_clamped_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = stringResource(R.string.salary_tile_monthly_take_home),
                    value = formatInr(result.monthlyInHand),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(R.string.salary_tile_annual_in_hand),
                    value = formatInr(result.annualInHand),
                    modifier = Modifier.weight(1f),
                )
            }

            SalaryRegimeCheckSection(
                selectedRegime = state.regime,
                selectedTax = result.tax.totalTax,
                otherRegime = otherRegime,
                otherTax = otherResult.tax.totalTax,
            )

            SegmentedSelector(
                options = listOf(false, true),
                selected = monthlyView,
                onSelected = { monthlyView = it },
                label = {
                    stringResource(
                        if (it) {
                            R.string.salary_breakdown_monthly
                        } else {
                            R.string.salary_breakdown_annual
                        },
                    )
                },
            )

            SectionCard(
                title = stringResource(R.string.salary_structure_title, periodLabel),
            ) {
                ResultRow(
                    stringResource(R.string.salary_ctc_row),
                    formatInr(result.annualCtc / periodDivisor),
                    emphasize = true,
                )
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
                ResultRow(
                    stringResource(R.string.salary_basic_row),
                    formatInr(result.basic / periodDivisor),
                )
                ResultRow(
                    stringResource(R.string.salary_hra_row),
                    formatInr(result.hra / periodDivisor),
                )
                ResultRow(
                    stringResource(R.string.salary_special_allowance_row),
                    formatInr(result.specialAllowance / periodDivisor),
                )
                ResultRow(
                    stringResource(R.string.salary_employer_pf_row),
                    formatInr(result.employerPf / periodDivisor),
                )
                ResultRow(
                    stringResource(R.string.salary_gratuity_row),
                    formatInr(result.gratuity / periodDivisor),
                )
                if (result.employerNps > 0) {
                    ResultRow(
                        stringResource(R.string.salary_employer_nps_row),
                        formatInr(result.employerNps / periodDivisor),
                    )
                }
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
                ResultRow(
                    stringResource(R.string.salary_gross_row),
                    formatInr(result.grossSalary / periodDivisor),
                    emphasize = true,
                    valueColor = moneyColors.positive,
                )
            }

            SectionCard(
                title =
                    stringResource(
                        R.string.salary_deductions_period_title,
                        periodLabel,
                    ),
            ) {
                ResultRow(
                    stringResource(R.string.salary_employee_pf_row),
                    stringResource(
                        R.string.value_negative,
                        formatInr(result.employeePf / periodDivisor),
                    ),
                    valueColor = moneyColors.deduction,
                )
                ResultRow(
                    stringResource(R.string.salary_pro_tax_row),
                    stringResource(
                        R.string.value_negative,
                        formatInr(result.professionalTax / periodDivisor),
                    ),
                    valueColor = moneyColors.deduction,
                )
                ResultRow(
                    stringResource(R.string.salary_tds_row),
                    stringResource(
                        R.string.value_negative,
                        formatInr(result.incomeTax / periodDivisor),
                    ),
                    valueColor = MaterialTheme.colorScheme.error,
                )
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
                ResultRow(
                    stringResource(R.string.salary_total_deductions_row),
                    stringResource(
                        R.string.value_negative,
                        formatInr(result.totalDeductions / periodDivisor),
                    ),
                    emphasize = true,
                    valueColor = moneyColors.deduction,
                )
            }

            if (state.regime == Regime.OLD || result.employerNps > 0.0) {
                SectionCard(
                    title =
                        stringResource(
                            R.string.salary_tax_deductions_period_title,
                            periodLabel,
                        ),
                ) {
                    if (result.employerNps > 0.0) {
                        ResultRow(
                            stringResource(R.string.salary_nps_applied_row),
                            formatInr(result.nps80CCD2Applied / periodDivisor),
                        )
                        if (result.employerNps > result.nps80CCD2Applied) {
                            ResultRow(
                                stringResource(R.string.salary_nps_above_cap_row),
                                formatInr(
                                    (result.employerNps - result.nps80CCD2Applied) /
                                        periodDivisor,
                                ),
                                valueColor = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    if (state.regime == Regime.OLD) {
                        ResultRow(
                            stringResource(R.string.salary_80c_applied_row),
                            formatInr(result.tax.section80CApplied / periodDivisor),
                        )
                        if (state.pfIn80c && result.employeePf > 0.0) {
                            ResultRow(
                                stringResource(R.string.salary_pf_counted_row),
                                formatInr(
                                    minOf(
                                        result.employeePf,
                                        InputLimits.section80CCap(state.fy),
                                    ) / periodDivisor,
                                ),
                            )
                        }
                    }
                }
            }

            SectionCard(title = stringResource(R.string.salary_take_home_title)) {
                ResultRow(
                    stringResource(R.string.salary_annual_in_hand_row),
                    formatInr(result.annualInHand),
                    emphasize = true,
                    valueColor = moneyColors.positive,
                )
                ResultRow(
                    stringResource(R.string.salary_monthly_in_hand_row),
                    formatInr(result.monthlyInHand),
                    emphasize = true,
                    valueColor = moneyColors.positive,
                )
                Spacer(Modifier.height(8.dp))
                val noteParts = mutableListOf<String>()
                noteParts.add(
                    stringResource(
                        R.string.salary_take_home_note_base,
                        state.regime.displayLabel(),
                        state.fy.label,
                        formatDecimal(result.tax.effectiveRate),
                    ),
                )
                if (result.employerNps > 0.0) {
                    noteParts.add(
                        stringResource(
                            R.string.salary_take_home_note_nps_applied,
                            formatInr(result.nps80CCD2Applied),
                        ),
                    )
                    val excess = result.employerNps - result.nps80CCD2Applied
                    if (excess > 0.0) {
                        noteParts.add(
                            stringResource(
                                R.string.salary_take_home_note_nps_excess,
                                formatInr(excess),
                            ),
                        )
                    }
                }
                if (state.regime == Regime.OLD) {
                    val cap80C = InputLimits.section80CCap(state.fy)
                    if (state.pfIn80c && result.employeePf > 0.0) {
                        noteParts.add(
                            stringResource(
                                R.string.salary_take_home_note_pf80c,
                                formatInr(result.employeePf),
                                formatInr(result.tax.section80CApplied),
                                formatInr(cap80C),
                            ),
                        )
                    } else if (result.tax.section80CApplied > 0.0) {
                        noteParts.add(
                            stringResource(
                                R.string.salary_take_home_note_80c,
                                formatInr(result.tax.section80CApplied),
                                formatInr(cap80C),
                            ),
                        )
                    }
                }
                Text(
                    noteParts.joinToString(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.salary_share_estimate_title)) {
                SummaryActions(summary = summary)
            }
        }
    } else {
        Box(
            Modifier.fillMaxWidth().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.salary_empty_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
