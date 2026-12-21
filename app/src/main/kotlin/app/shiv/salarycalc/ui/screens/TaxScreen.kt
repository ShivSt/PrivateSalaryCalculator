package app.shiv.salarycalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxResult
import app.shiv.salarycalc.ui.buildTaxSummary
import app.shiv.salarycalc.ui.components.AdaptiveTwoPane
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.CardShape
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SummaryActions
import app.shiv.salarycalc.ui.components.WithTooltip
import app.shiv.salarycalc.ui.components.fields.AgeBandChooser
import app.shiv.salarycalc.ui.components.fields.DeductionAmount
import app.shiv.salarycalc.ui.components.fields.DeductionsSection
import app.shiv.salarycalc.ui.components.fields.PfIn80CToggle
import app.shiv.salarycalc.ui.components.fields.RegimeSelector
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatCompactInr
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.sections.tax.HraCalculatorSection
import app.shiv.salarycalc.ui.sections.tax.Section80CTrackerSection
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.toAmount
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun TaxScreen(state: CalculatorState, modifier: Modifier = Modifier) {
    val gross = state.income.toAmount()
    // Employee PF comes from the Salary tab's CTC/basic split so 80C agrees across tabs.
    val employeePf = CalculatorProjections.employeePf(state)
    // Basic and HRA from the Salary tab split, offered as a shortcut in the HRA calculator.
    val salaryBasic = CalculatorProjections.salaryBasic(state)
    val salaryHra = CalculatorProjections.salaryHra(state)
    val npsBasic = CalculatorProjections.npsBasic(state)
    val maxEmployerNps = CalculatorProjections.taxEmployerNpsCap(state)
    val otherRegime = if (state.regime == Regime.NEW) Regime.OLD else Regime.NEW
    val max80C = CalculatorProjections.section80CInputCap(state)
    val max80D = InputLimits.section80DCap(state.ageBand, state.fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(state.fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(state.fy)
    val maxHraExemption = CalculatorProjections.hraExemptionInputCap(state)
    val maxAmount = InputLimits.MAX_ANNUAL_AMOUNT
    val employerNpsRatePercent = CalculatorProjections.employerNpsRatePercent(state)
    val fyCfg = TaxData.config(state.fy)
    val salaryCfg = fyCfg.salary
    val newNpsRatePercent = InputLimits.employerNpsRatePercent(Regime.NEW, state.fy)
    val oldNpsRatePercent = InputLimits.employerNpsRatePercent(Regime.OLD, state.fy)
    val hapticReset = rememberHapticClick { state.resetTaxInputs() }
    val resetTooltip = stringResource(R.string.tooltip_reset_tax_inputs)

    val selectedRes = CalculatorProjections.taxResult(state)
    val otherRes = CalculatorProjections.taxResult(
        state,
        grossIncome = gross,
        regime = otherRegime
    )
    val hasIncome = gross > 0
    val context = LocalContext.current
    val summary = remember(context, selectedRes) { buildTaxSummary(context, selectedRes) }
    val hapticUseSalaryBasic = rememberHapticClick {
        state.taxBasic = salaryBasic.roundToLong().toString()
    }

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            SectionCard(title = stringResource(R.string.tax_fy_regime_title)) {
                RegimeSelector(
                    selected = state.regime,
                    onSelected = { state.regime = it },
                    showLabel = false
                )
            }

            SectionCard(title = stringResource(R.string.tax_income_details_title)) {
                AmountField(
                    label = stringResource(R.string.tax_income_label),
                    value = state.income,
                    onValueChange = { state.income = it },
                    supporting = stringResource(R.string.tax_income_supporting),
                    maxValue = maxAmount
                )
                Spacer(Modifier.height(8.dp))
                LabeledSwitch(
                    label = stringResource(R.string.tax_salaried_label),
                    checked = state.salaried,
                    onCheckedChange = { state.salaried = it }
                )
                AnimatedVisibility(visible = state.salaried) {
                    Column {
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
                }
                Spacer(Modifier.height(8.dp))
                AmountField(
                    label = stringResource(R.string.tax_basic_label),
                    value = state.taxBasic,
                    onValueChange = { state.taxBasic = it },
                    supporting = if (salaryBasic > 0.0) {
                        stringResource(
                            R.string.tax_basic_supporting_with_salary,
                            newNpsRatePercent,
                            oldNpsRatePercent,
                            formatInr(salaryBasic)
                        )
                    } else {
                        stringResource(
                            R.string.tax_basic_supporting_no_salary,
                            newNpsRatePercent,
                            oldNpsRatePercent
                        )
                    },
                    maxValue = maxAmount
                )
                if (salaryBasic > 0.0) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = hapticUseSalaryBasic,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                R.string.tax_use_basic_button,
                                formatInr(salaryBasic)
                            )
                        )
                    }
                }
                AnimatedVisibility(visible = state.regime == Regime.OLD) {
                    Column {
                        Spacer(Modifier.height(4.dp))
                        AgeBandChooser(
                            selected = state.ageBand,
                            onSelected = { state.ageBand = it }
                        )
                    }
                }
            }

            DeductionsSection(
                title = stringResource(R.string.deductions_title),
                initiallyExpanded = true,
                regime = state.regime,
                employerNps = DeductionAmount(
                    label = stringResource(R.string.tax_employer_nps_label),
                    value = state.dNps2,
                    onValueChange = { state.dNps2 = it },
                    supporting = if (npsBasic > 0.0) {
                        stringResource(
                            R.string.tax_employer_nps_supporting_known,
                            formatInr(maxEmployerNps),
                            employerNpsRatePercent
                        )
                    } else {
                        stringResource(
                            R.string.tax_employer_nps_supporting_unknown,
                            employerNpsRatePercent
                        )
                    },
                    maxValue = maxEmployerNps
                ),
                section80C = DeductionAmount(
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
                            formatInr(employeePf),
                            formatInr(max80C),
                            formatInr(InputLimits.section80CCap(state.fy))
                        )
                    } else {
                        stringResource(R.string.supporting_80c_plain, formatInr(max80C))
                    },
                    maxValue = max80C
                ),
                pfIn80C = PfIn80CToggle(
                    checked = state.pfIn80c,
                    onCheckedChange = { state.pfIn80c = it },
                    supporting = if (employeePf > 0) {
                        stringResource(
                            R.string.desc_pf_in_80c_tax_with_pf,
                            formatInr(employeePf),
                            formatInr(InputLimits.section80CCap(state.fy))
                        )
                    } else {
                        stringResource(
                            R.string.desc_pf_in_80c_tax_no_pf,
                            formatInr(InputLimits.section80CCap(state.fy))
                        )
                    }
                ),
                section80D = DeductionAmount(
                    label = stringResource(R.string.label_80d, formatInr(max80D)),
                    value = state.d80d,
                    onValueChange = { state.d80d = it },
                    supporting = stringResource(R.string.supporting_80d),
                    maxValue = max80D
                ),
                nps80CCD1B = DeductionAmount(
                    label = stringResource(
                        R.string.label_nps_80ccd1b,
                        formatInr(max80CCD1B)
                    ),
                    value = state.dNps1b,
                    onValueChange = { state.dNps1b = it },
                    maxValue = max80CCD1B
                ),
                homeLoanInterest = DeductionAmount(
                    label = stringResource(
                        R.string.label_home_loan_interest,
                        formatInr(maxHomeLoan)
                    ),
                    value = state.dHome,
                    onValueChange = { state.dHome = it },
                    maxValue = maxHomeLoan
                ),
                hraExemption = DeductionAmount(
                    label = stringResource(R.string.label_hra_exemption),
                    value = state.dHra,
                    onValueChange = { state.dHra = it },
                    supporting = if (salaryHra > 0.0) {
                        stringResource(
                            R.string.supporting_hra_with_hra,
                            formatInr(salaryHra)
                        )
                    } else {
                        stringResource(R.string.supporting_hra_unknown_tax)
                    },
                    maxValue = maxHraExemption
                ),
                otherDeductions = DeductionAmount(
                    label = stringResource(R.string.label_other_deductions_tax),
                    value = state.dOther,
                    onValueChange = { state.dOther = it },
                    maxValue = maxAmount
                ),
                newRegimeNote = stringResource(R.string.tax_new_regime_note)
            )

            AnimatedVisibility(visible = state.regime == Regime.OLD) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    HraCalculatorSection(
                        state = state,
                        salaryBasic = salaryBasic,
                        salaryHra = salaryHra
                    )
                    Section80CTrackerSection(state = state, employeePf = employeePf)
                }
            }
        },
        results = {
            AnimatedVisibility(visible = hasIncome) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    RegimeDetailCard(selectedRes)
                    OtherRegimeLine(selected = selectedRes, other = otherRes)
                    SectionCard(title = stringResource(R.string.salary_share_estimate_title)) {
                        SummaryActions(summary = summary)
                    }
                    Text(
                        stringResource(
                            R.string.tax_footer_note,
                            state.fy.label,
                            state.fy.assessmentYear,
                            (fyCfg.cessRate * 100).roundToInt(),
                            fyCfg.surchargeBands.joinToString("/") {
                                formatCompactInr(it.incomeAbove)
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            if (!hasIncome) {
                Box(
                    Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.tax_empty_prompt),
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
                    Text(stringResource(R.string.reset_tax_inputs))
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    )
}

@Composable
private fun RegimeDetailCard(r: TaxResult) {
    SectionCard(title = stringResource(R.string.tax_detail_title, r.regime.displayLabel())) {
        ResultRow(stringResource(R.string.row_gross_income), formatInr(r.grossIncome))
        if (r.nps80CCD2Applied > 0.0) {
            ResultRow(
                stringResource(R.string.row_nps_applied),
                formatInr(r.nps80CCD2Applied)
            )
        }
        if (r.section80CApplied > 0.0) {
            ResultRow(
                stringResource(R.string.row_80c_applied),
                formatInr(r.section80CApplied)
            )
        }
        ResultRow(
            stringResource(R.string.row_total_deductions),
            stringResource(R.string.value_negative, formatInr(r.totalDeductions))
        )
        ResultRow(
            stringResource(R.string.row_taxable_income),
            formatInr(r.taxableIncome),
            emphasize = true
        )
        HorizontalDivider(
            Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )
        ResultRow(
            stringResource(R.string.row_tax_before_rebate),
            formatInr(r.taxBeforeRebate)
        )
        if (r.rebate87A > 0) {
            ResultRow(
                stringResource(R.string.row_rebate_87a),
                stringResource(R.string.value_negative, formatInr(r.rebate87A))
            )
        }
        if (r.surcharge > 0) {
            ResultRow(stringResource(R.string.row_surcharge), formatInr(r.surcharge))
        }
        ResultRow(stringResource(R.string.row_cess), formatInr(r.cess))
        HorizontalDivider(
            Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )
        ResultRow(
            stringResource(R.string.row_total_tax_annual),
            formatInr(r.totalTax),
            emphasize = true
        )
        ResultRow(stringResource(R.string.row_per_month), formatInr(r.monthlyTax))
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.tax_effective_rate, formatDecimal(r.effectiveRate, 2)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OtherRegimeLine(selected: TaxResult, other: TaxResult) {
    val diff = other.totalTax - selected.totalTax
    val verdict = when {
        diff > 0 -> stringResource(R.string.tax_other_more, formatInr(diff))
        diff < 0 -> stringResource(R.string.tax_other_less, formatInr(-diff))
        else -> stringResource(R.string.tax_other_same)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(
                    R.string.tax_other_heading,
                    other.regime.displayLabel(),
                    formatInr(other.totalTax)
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.tax_other_body, verdict),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
