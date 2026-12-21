package app.shiv.salarycalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.AppDefaults
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.buildSalarySummary
import app.shiv.salarycalc.ui.components.AdaptiveTwoPane
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.ChipChooser
import app.shiv.salarycalc.ui.components.ExpandableSectionCard
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.components.StatTile
import app.shiv.salarycalc.ui.components.SummaryActions
import app.shiv.salarycalc.ui.components.WithTooltip
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.toAmount
import app.shiv.salarycalc.ui.toAmountOrNull
import kotlin.math.roundToInt

private val ctcPresets: List<Pair<Int, Double>> = listOf(
    R.string.salary_preset_12l to 1_200_000.0,
    R.string.salary_preset_20l to 2_000_000.0,
    R.string.salary_preset_30l to 3_000_000.0,
    R.string.salary_preset_50l to 5_000_000.0
)

@Composable
fun SalaryScreen(state: CalculatorState, modifier: Modifier = Modifier) {
    val inputs = CalculatorProjections.salaryInputs(state)
    val result = remember(inputs) { SalaryCalculator.calculate(inputs) }
    val otherRegime = if (state.regime == Regime.NEW) Regime.OLD else Regime.NEW
    val otherResult = remember(inputs) {
        SalaryCalculator.calculate(inputs.copy(regime = otherRegime))
    }
    val max80C = CalculatorProjections.section80CInputCap(state)
    val max80D = InputLimits.section80DCap(state.ageBand, state.fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(state.fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(state.fy)
    val maxEmployerNps = CalculatorProjections.salaryEmployerNpsCap(state)
    val maxHraExemption = CalculatorProjections.hraExemptionInputCap(state)
    val maxAmount = InputLimits.MAX_ANNUAL_AMOUNT
    val hasCtc = inputs.annualCtc > 0
    val context = LocalContext.current
    val summary = remember(context, inputs, result) {
        buildSalarySummary(context, inputs, result)
    }
    val moneyColors = LocalSalaryCalcColors.current
    // Issue #24: switch the structure/deductions cards between annual and monthly figures.
    var monthlyView by rememberSaveable { mutableStateOf(false) }
    val periodDivisor = if (monthlyView) 12.0 else 1.0
    val periodLabel = stringResource(
        if (monthlyView) R.string.period_monthly else R.string.period_annual
    )
    val metroLabel = stringResource(
        if (state.metro) R.string.salary_metro else R.string.salary_non_metro
    )
    val employerNpsRatePercent = CalculatorProjections.employerNpsRatePercent(state)
    val salaryCfg = TaxData.config(state.fy).salary
    val pfRatePercent = (salaryCfg.pfRate * 100).roundToInt()
    val hapticReset = rememberHapticClick { state.resetSalaryInputs() }
    val resetTooltip = stringResource(R.string.tooltip_reset_salary_inputs)

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            SectionCard(title = stringResource(R.string.your_ctc_title)) {
                AmountField(
                    label = stringResource(R.string.salary_ctc_label),
                    value = state.ctc,
                    onValueChange = { state.ctc = it },
                    supporting = stringResource(R.string.salary_ctc_supporting),
                    maxValue = maxAmount
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.salary_quick_presets),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                ChipChooser(
                    options = ctcPresets,
                    selected = ctcPresets.firstOrNull { (_, amount) ->
                        state.ctc.toAmountOrNull() == amount
                    },
                    onSelected = { (_, amount) -> state.ctc = amount.toLong().toString() },
                    label = { stringResource(it.first) }
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.label_tax_regime),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                SegmentedSelector(
                    options = listOf(Regime.NEW, Regime.OLD),
                    selected = state.regime,
                    onSelected = { state.regime = it },
                    label = { it.displayLabel() }
                )
                AnimatedVisibility(visible = state.regime == Regime.OLD) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            stringResource(R.string.label_age_group),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        ChipChooser(
                            options = AgeBand.entries,
                            selected = state.ageBand,
                            onSelected = { state.ageBand = it },
                            label = { it.displayLabel() }
                        )
                    }
                }
            }

            ExpandableSectionCard(
                title = stringResource(R.string.salary_assumptions_title),
                subtitle = stringResource(
                    R.string.salary_assumptions_subtitle,
                    state.basicPercent.toInt(),
                    metroLabel
                )
            ) {
                Text(
                    stringResource(R.string.salary_basic_percent, state.basicPercent.toInt()),
                    style = MaterialTheme.typography.bodyLarge
                )
                Slider(
                    value = state.basicPercent,
                    onValueChange = { state.basicPercent = it },
                    valueRange = AppDefaults.BASIC_PERCENT_MIN..AppDefaults.BASIC_PERCENT_MAX,
                    steps = AppDefaults.BASIC_PERCENT_STEPS
                )
                LabeledSwitch(
                    label = stringResource(R.string.label_metro_city),
                    description = stringResource(
                        R.string.desc_metro_hra,
                        (salaryCfg.hraMetroPercent * 100).roundToInt(),
                        (salaryCfg.hraNonMetroPercent * 100).roundToInt()
                    ),
                    checked = state.metro,
                    onCheckedChange = { state.metro = it }
                )
                LabeledSwitch(
                    label = stringResource(
                        R.string.salary_pf_cap_label,
                        formatInr(salaryCfg.pfWageCeiling)
                    ),
                    description = stringResource(
                        R.string.salary_pf_cap_desc,
                        formatInr(salaryCfg.pfMonthlyAtCeiling),
                        pfRatePercent
                    ),
                    checked = state.pfCapped,
                    onCheckedChange = { state.pfCapped = it }
                )
                LabeledSwitch(
                    label = stringResource(R.string.salary_gratuity_label),
                    description = stringResource(
                        R.string.salary_gratuity_desc,
                        formatDecimal(salaryCfg.gratuityRate * 100, 2)
                    ),
                    checked = state.gratuity,
                    onCheckedChange = { state.gratuity = it }
                )
                Spacer(Modifier.height(8.dp))
                AmountField(
                    label = stringResource(R.string.professional_tax_annual_label),
                    value = state.proTax,
                    onValueChange = { state.proTax = it },
                    supporting = stringResource(
                        R.string.professional_tax_supporting,
                        formatInr(salaryCfg.professionalTaxDefault),
                        formatInr(salaryCfg.professionalTaxMax)
                    ),
                    maxValue = InputLimits.professionalTaxMax(state.fy)
                )
            }

            ExpandableSectionCard(
                title = stringResource(R.string.deductions_title),
                initiallyExpanded = true
            ) {
                AmountField(
                    label = stringResource(R.string.salary_employer_nps_label),
                    value = state.employerNps,
                    onValueChange = { state.employerNps = it },
                    supporting = stringResource(
                        R.string.salary_employer_nps_supporting,
                        employerNpsRatePercent,
                        formatInr(maxEmployerNps)
                    ),
                    maxValue = maxEmployerNps
                )
                AnimatedVisibility(visible = state.regime == Regime.OLD) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        AmountField(
                            label = if (state.pfIn80c) {
                                stringResource(R.string.label_80c_excluding_pf)
                            } else {
                                stringResource(
                                    R.string.label_80c_max,
                                    formatInr(InputLimits.section80CCap(state.fy))
                                )
                            },
                            value = state.d80c,
                            onValueChange = { state.d80c = it },
                            supporting = if (state.pfIn80c) {
                                stringResource(
                                    R.string.supporting_80c_with_pf,
                                    formatInr(result.employeePf),
                                    formatInr(max80C),
                                    formatInr(InputLimits.section80CCap(state.fy))
                                )
                            } else {
                                stringResource(
                                    R.string.supporting_80c_plain,
                                    formatInr(max80C)
                                )
                            },
                            maxValue = max80C
                        )
                        Spacer(Modifier.height(4.dp))
                        LabeledSwitch(
                            label = stringResource(R.string.label_pf_in_80c),
                            description = stringResource(
                                R.string.desc_pf_in_80c_salary,
                                formatInr(result.employeePf),
                                formatInr(InputLimits.section80CCap(state.fy))
                            ),
                            checked = state.pfIn80c,
                            onCheckedChange = { state.pfIn80c = it }
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            label = stringResource(R.string.label_80d, formatInr(max80D)),
                            value = state.d80d,
                            onValueChange = { state.d80d = it },
                            supporting = stringResource(R.string.supporting_80d),
                            maxValue = max80D
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            stringResource(
                                R.string.label_nps_80ccd1b,
                                formatInr(max80CCD1B)
                            ),
                            state.dNps1b,
                            { state.dNps1b = it },
                            maxValue = max80CCD1B
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            stringResource(
                                R.string.label_home_loan_interest,
                                formatInr(maxHomeLoan)
                            ),
                            state.dHome,
                            { state.dHome = it },
                            maxValue = maxHomeLoan
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            stringResource(R.string.label_hra_exemption),
                            state.dHra,
                            { state.dHra = it },
                            supporting = if (result.hra > 0.0) {
                                stringResource(
                                    R.string.supporting_hra_with_hra,
                                    formatInr(result.hra)
                                )
                            } else {
                                stringResource(R.string.supporting_hra_unknown_salary)
                            },
                            maxValue = maxHraExemption
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            stringResource(R.string.label_other_deductions_salary),
                            state.dOther,
                            { state.dOther = it },
                            maxValue = maxAmount
                        )
                    }
                }
                AnimatedVisibility(visible = state.regime == Regime.NEW) {
                    Text(
                        stringResource(R.string.salary_new_regime_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        results = {
            if (hasCtc) {
                if (result.structureClamped) {
                    // Basic + HRA don't fit in the cash gross: block the breakdown instead of
                    // showing an invalid structure with a negative special allowance.
                    SectionCard(title = stringResource(R.string.salary_structure_clamped_title)) {
                        Text(
                            stringResource(R.string.salary_structure_clamped_body),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            label = stringResource(R.string.salary_tile_monthly_take_home),
                            value = formatInr(result.monthlyInHand),
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = stringResource(R.string.salary_tile_annual_in_hand),
                            value = formatInr(result.annualInHand),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    RegimeCheckCard(
                        selectedRegime = state.regime,
                        selectedTax = result.tax.totalTax,
                        otherRegime = otherRegime,
                        otherTax = otherResult.tax.totalTax
                    )

                    SegmentedSelector(
                        options = listOf(false, true),
                        selected = monthlyView,
                        onSelected = { monthlyView = it },
                        label = {
                            stringResource(
                                if (it) R.string.salary_breakdown_monthly
                                else R.string.salary_breakdown_annual
                            )
                        }
                    )

                    SectionCard(
                        title = stringResource(R.string.salary_structure_title, periodLabel)
                    ) {
                        ResultRow(
                            stringResource(R.string.salary_ctc_row),
                            formatInr(result.annualCtc / periodDivisor),
                            emphasize = true
                        )
                        HorizontalDivider(
                            Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                        ResultRow(
                            stringResource(R.string.salary_basic_row),
                            formatInr(result.basic / periodDivisor)
                        )
                        ResultRow(
                            stringResource(R.string.salary_hra_row),
                            formatInr(result.hra / periodDivisor)
                        )
                        ResultRow(
                            stringResource(R.string.salary_special_allowance_row),
                            formatInr(result.specialAllowance / periodDivisor)
                        )
                        ResultRow(
                            stringResource(R.string.salary_employer_pf_row),
                            formatInr(result.employerPf / periodDivisor)
                        )
                        ResultRow(
                            stringResource(R.string.salary_gratuity_row),
                            formatInr(result.gratuity / periodDivisor)
                        )
                        if (result.employerNps > 0) {
                            ResultRow(
                                stringResource(R.string.salary_employer_nps_row),
                                formatInr(result.employerNps / periodDivisor)
                            )
                        }
                        HorizontalDivider(
                            Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                        ResultRow(
                            stringResource(R.string.salary_gross_row),
                            formatInr(result.grossSalary / periodDivisor),
                            emphasize = true,
                            valueColor = moneyColors.positive
                        )
                    }

                    SectionCard(
                        title = stringResource(
                            R.string.salary_deductions_period_title,
                            periodLabel
                        )
                    ) {
                        ResultRow(
                            stringResource(R.string.salary_employee_pf_row),
                            stringResource(
                                R.string.value_negative,
                                formatInr(result.employeePf / periodDivisor)
                            ),
                            valueColor = moneyColors.deduction
                        )
                        ResultRow(
                            stringResource(R.string.salary_pro_tax_row),
                            stringResource(
                                R.string.value_negative,
                                formatInr(result.professionalTax / periodDivisor)
                            ),
                            valueColor = moneyColors.deduction
                        )
                        ResultRow(
                            stringResource(R.string.salary_tds_row),
                            stringResource(
                                R.string.value_negative,
                                formatInr(result.incomeTax / periodDivisor)
                            ),
                            valueColor = MaterialTheme.colorScheme.error
                        )
                        HorizontalDivider(
                            Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                        ResultRow(
                            stringResource(R.string.salary_total_deductions_row),
                            stringResource(
                                R.string.value_negative,
                                formatInr(result.totalDeductions / periodDivisor)
                            ),
                            emphasize = true,
                            valueColor = moneyColors.deduction
                        )
                    }

                    if (state.regime == Regime.OLD || result.employerNps > 0.0) {
                        SectionCard(
                            title = stringResource(
                                R.string.salary_tax_deductions_period_title,
                                periodLabel
                            )
                        ) {
                            if (result.employerNps > 0.0) {
                                ResultRow(
                                    stringResource(R.string.salary_nps_applied_row),
                                    formatInr(result.nps80CCD2Applied / periodDivisor)
                                )
                                if (result.employerNps > result.nps80CCD2Applied) {
                                    ResultRow(
                                        stringResource(R.string.salary_nps_above_cap_row),
                                        formatInr(
                                            (result.employerNps - result.nps80CCD2Applied) /
                                                periodDivisor
                                        ),
                                        valueColor = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (state.regime == Regime.OLD) {
                                ResultRow(
                                    stringResource(R.string.salary_80c_applied_row),
                                    formatInr(result.tax.section80CApplied / periodDivisor)
                                )
                                if (state.pfIn80c && result.employeePf > 0.0) {
                                    ResultRow(
                                        stringResource(R.string.salary_pf_counted_row),
                                        formatInr(
                                            minOf(
                                                result.employeePf,
                                                InputLimits.section80CCap(state.fy)
                                            ) / periodDivisor
                                        )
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
                            valueColor = moneyColors.positive
                        )
                        ResultRow(
                            stringResource(R.string.salary_monthly_in_hand_row),
                            formatInr(result.monthlyInHand),
                            emphasize = true,
                            valueColor = moneyColors.positive
                        )
                        Spacer(Modifier.height(8.dp))
                        val noteParts = mutableListOf<String>()
                        noteParts.add(
                            stringResource(
                                R.string.salary_take_home_note_base,
                                state.regime.displayLabel(),
                                state.fy.label,
                                formatDecimal(result.tax.effectiveRate)
                            )
                        )
                        if (result.employerNps > 0.0) {
                            noteParts.add(
                                stringResource(
                                    R.string.salary_take_home_note_nps_applied,
                                    formatInr(result.nps80CCD2Applied)
                                )
                            )
                            val excess = result.employerNps - result.nps80CCD2Applied
                            if (excess > 0.0) {
                                noteParts.add(
                                    stringResource(
                                        R.string.salary_take_home_note_nps_excess,
                                        formatInr(excess)
                                    )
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
                                        formatInr(cap80C)
                                    )
                                )
                            } else if (result.tax.section80CApplied > 0.0) {
                                noteParts.add(
                                    stringResource(
                                        R.string.salary_take_home_note_80c,
                                        formatInr(result.tax.section80CApplied),
                                        formatInr(cap80C)
                                    )
                                )
                            }
                        }
                        Text(
                            noteParts.joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SectionCard(title = stringResource(R.string.salary_share_estimate_title)) {
                        SummaryActions(summary = summary)
                    }
                }
            } else {
                Box(
                    Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.salary_empty_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            WithTooltip(tooltip = resetTooltip, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = hapticReset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.reset_salary_inputs))
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    )
}

/**
 * Compares the selected regime's estimated annual tax with the other regime, using the same
 * salary inputs and the old-regime deductions currently entered.
 */
@Composable
private fun RegimeCheckCard(
    selectedRegime: Regime,
    selectedTax: Double,
    otherRegime: Regime,
    otherTax: Double
) {
    val selectedName = selectedRegime.displayLabel()
    val otherDisplayName = otherRegime.displayLabel()
    val otherName = stringResource(
        if (otherRegime == Regime.NEW) R.string.regime_new_lower
        else R.string.regime_old_lower
    )
    val headline: String
    val detail: String
    when {
        otherTax < selectedTax -> {
            headline = stringResource(
                R.string.salary_regime_save,
                otherName,
                formatInr(selectedTax - otherTax)
            )
            detail = stringResource(
                R.string.salary_regime_switch_detail,
                selectedName,
                otherDisplayName
            )
        }
        otherTax > selectedTax -> {
            headline = stringResource(R.string.salary_regime_cheaper)
            detail = stringResource(
                R.string.salary_regime_cost_more,
                otherName,
                formatInr(otherTax - selectedTax)
            )
        }
        else -> {
            headline = stringResource(R.string.salary_regime_same)
            detail = stringResource(R.string.salary_regime_same_detail)
        }
    }
    val note = stringResource(
        if (selectedRegime == Regime.NEW) R.string.salary_regime_note_new
        else R.string.salary_regime_note_old
    )

    SectionCard(title = stringResource(R.string.salary_regime_check_title)) {
        ResultRow(
            stringResource(R.string.salary_regime_selected, selectedName),
            formatInr(selectedTax)
        )
        ResultRow(
            stringResource(R.string.salary_regime_comparison, otherDisplayName),
            formatInr(otherTax)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = headline,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (otherTax == selectedTax) MaterialTheme.colorScheme.onSurface
            else LocalSalaryCalcColors.current.positive
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = note,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
