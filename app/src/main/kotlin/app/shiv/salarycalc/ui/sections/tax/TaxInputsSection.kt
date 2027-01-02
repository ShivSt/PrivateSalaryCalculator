// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.tax

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.EmployerType
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.components.fields.AgeBandChooser
import app.shiv.salarycalc.ui.components.fields.DeductionAmount
import app.shiv.salarycalc.ui.components.fields.DeductionsSection
import app.shiv.salarycalc.ui.components.fields.PfIn80CToggle
import app.shiv.salarycalc.ui.components.fields.RegimeSelector
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.Spacing
import kotlin.math.roundToLong

@Composable
fun TaxInputsSection(state: CalculatorState) {
    val maxAmount = InputLimits.MAX_ANNUAL_AMOUNT
    val salaryBasic = CalculatorProjections.salaryBasic(state)
    val employerNpsRatePercent = CalculatorProjections.employerNpsRatePercent(state)
    val newNpsRatePercent = InputLimits.employerNpsRatePercent(Regime.NEW, state.fy, state.employerType)
    val oldNpsRatePercent = InputLimits.employerNpsRatePercent(Regime.OLD, state.fy, state.employerType)
    val salaryCfg = TaxData.config(state.fy).salary
    val maxEmployerNps = CalculatorProjections.taxEmployerNpsCap(state)
    val employeePf = CalculatorProjections.employeePf(state)
    val salaryHra = CalculatorProjections.salaryHra(state)
    val npsBasic = CalculatorProjections.npsBasic(state)
    val max80C = CalculatorProjections.section80CInputCap(state)
    val max80D = InputLimits.section80DCap(state.ageBand, state.fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(state.fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(state.fy)
    val maxHraExemption = CalculatorProjections.hraExemptionInputCap(state)
    val hapticUseSalaryBasic =
        rememberHapticClick {
            state.taxBasic = salaryBasic.roundToLong().toString()
        }
    SectionCard(title = stringResource(R.string.tax_fy_regime_title)) {
        RegimeSelector(
            selected = state.regime,
            onSelected = { state.regime = it },
            showLabel = false,
        )
    }

    SectionCard(title = stringResource(R.string.tax_income_details_title)) {
        AmountField(
            label = stringResource(R.string.tax_income_label),
            value = state.income,
            onValueChange = { state.income = it },
            maxValue = maxAmount,
        )
        Spacer(Modifier.height(Spacing.StandardGap))
        LabeledSwitch(
            label = stringResource(R.string.tax_salaried_label),
            checked = state.salaried,
            onCheckedChange = { state.salaried = it },
        )
        AnimatedVisibility(visible = state.salaried) {
            Column {
                Spacer(Modifier.height(Spacing.StandardGap))
                Text(
                    stringResource(R.string.tax_employer_type_label),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(Spacing.SmallGap))
                SegmentedSelector(
                    options = EmployerType.entries,
                    selected = state.employerType,
                    onSelected = { state.employerType = it },
                    label = { it.displayLabel() },
                )
            }
        }
        AnimatedVisibility(visible = state.salaried) {
            Column {
                Spacer(Modifier.height(Spacing.StandardGap))
                AmountField(
                    label = stringResource(R.string.professional_tax_annual_label),
                    value = state.proTax,
                    onValueChange = { state.proTax = it },
                    supporting =
                        stringResource(
                            R.string.professional_tax_supporting,
                            formatInr(salaryCfg.professionalTaxDefault),
                            formatInr(salaryCfg.professionalTaxMax),
                        ),
                    maxValue = InputLimits.professionalTaxMax(state.fy),
                )
            }
        }
        AnimatedVisibility(visible = state.salaried) {
            Column {
                Spacer(Modifier.height(Spacing.StandardGap))
                AmountField(
                    label = stringResource(R.string.tax_basic_label),
                    value = state.taxBasic,
                    onValueChange = { state.taxBasic = it },
                    supporting =
                        if (state.employerType == EmployerType.GOVERNMENT) {
                            stringResource(R.string.tax_basic_supporting_government)
                        } else if (salaryBasic > 0.0) {
                            stringResource(
                                R.string.tax_basic_supporting_with_salary,
                                newNpsRatePercent,
                                oldNpsRatePercent,
                                formatInr(salaryBasic),
                            )
                        } else {
                            stringResource(
                                R.string.tax_basic_supporting_no_salary,
                                newNpsRatePercent,
                                oldNpsRatePercent,
                            )
                        },
                    maxValue = maxAmount,
                )
                if (salaryBasic > 0.0) {
                    Spacer(Modifier.height(Spacing.Sm))
                    OutlinedButton(
                        onClick = hapticUseSalaryBasic,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                R.string.tax_use_basic_button,
                                formatInr(salaryBasic),
                            ),
                        )
                    }
                }
            }
        }
        // Government employer NPS 80CCD(2) is capped on basic + DA (s.124(13)(b)).
        AnimatedVisibility(
            visible = state.salaried && state.employerType == EmployerType.GOVERNMENT,
        ) {
            Column {
                Spacer(Modifier.height(Spacing.StandardGap))
                AmountField(
                    label = stringResource(R.string.tax_da_label),
                    value = state.taxDa,
                    onValueChange = { state.taxDa = it },
                    supporting = stringResource(R.string.tax_da_supporting),
                    maxValue = maxAmount,
                )
            }
        }
        AnimatedVisibility(visible = state.regime == Regime.OLD) {
            Column {
                Spacer(Modifier.height(Spacing.SmallGap))
                AgeBandChooser(
                    selected = state.ageBand,
                    onSelected = { state.ageBand = it },
                )
            }
        }
    }

    DeductionsSection(
        title = stringResource(R.string.deductions_title),
        initiallyExpanded = true,
        regime = state.regime,
        salaried = state.salaried,
        employerNps =
            DeductionAmount(
                label = stringResource(R.string.tax_employer_nps_label),
                value = state.dNps2,
                onValueChange = { state.dNps2 = it },
                supporting =
                    if (npsBasic > 0.0) {
                        stringResource(
                            R.string.tax_employer_nps_supporting_known,
                            formatInr(maxEmployerNps),
                            employerNpsRatePercent,
                        )
                    } else {
                        stringResource(
                            R.string.tax_employer_nps_supporting_unknown,
                            employerNpsRatePercent,
                        )
                    },
                maxValue = maxEmployerNps,
            ),
        section80C =
            DeductionAmount(
                label =
                    if (state.salaried && state.pfIn80c) {
                        stringResource(R.string.label_80c_excluding_pf)
                    } else {
                        stringResource(
                            R.string.label_80c_max,
                            formatInr(InputLimits.section80CCap(state.fy)),
                        )
                    },
                value = state.d80c,
                onValueChange = { state.d80c = it },
                supporting =
                    if (state.salaried && state.pfIn80c) {
                        stringResource(
                            R.string.supporting_80c_with_pf,
                            formatInr(employeePf),
                            formatInr(max80C),
                            formatInr(InputLimits.section80CCap(state.fy)),
                        )
                    } else {
                        stringResource(R.string.supporting_80c_plain, formatInr(max80C))
                    },
                maxValue = max80C,
            ),
        pfIn80C =
            PfIn80CToggle(
                checked = state.pfIn80c,
                onCheckedChange = { state.pfIn80c = it },
                supporting =
                    if (employeePf > 0) {
                        stringResource(
                            R.string.desc_pf_in_80c_tax_with_pf,
                            formatInr(employeePf),
                            formatInr(InputLimits.section80CCap(state.fy)),
                        )
                    } else {
                        stringResource(
                            R.string.desc_pf_in_80c_tax_no_pf,
                            formatInr(InputLimits.section80CCap(state.fy)),
                        )
                    },
            ),
        section80D =
            DeductionAmount(
                label = stringResource(R.string.label_80d, formatInr(max80D)),
                value = state.d80d,
                onValueChange = { state.d80d = it },
                supporting = stringResource(R.string.supporting_80d),
                maxValue = max80D,
            ),
        nps80CCD1B =
            DeductionAmount(
                label =
                    stringResource(
                        R.string.label_nps_80ccd1b,
                        formatInr(max80CCD1B),
                    ),
                value = state.dNps1b,
                onValueChange = { state.dNps1b = it },
                maxValue = max80CCD1B,
            ),
        homeLoanInterest =
            DeductionAmount(
                label =
                    stringResource(
                        R.string.label_home_loan_interest,
                        formatInr(maxHomeLoan),
                    ),
                value = state.dHome,
                onValueChange = { state.dHome = it },
                maxValue = maxHomeLoan,
            ),
        hraExemption =
            DeductionAmount(
                label = stringResource(R.string.label_hra_exemption),
                value = state.dHra,
                onValueChange = { state.dHra = it },
                supporting =
                    if (salaryHra > 0.0) {
                        stringResource(
                            R.string.supporting_hra_with_hra,
                            formatInr(salaryHra),
                        )
                    } else {
                        stringResource(R.string.supporting_hra_unknown_tax)
                    },
                maxValue = maxHraExemption,
            ),
        otherDeductions =
            DeductionAmount(
                label = stringResource(R.string.label_other_deductions_tax),
                value = state.dOther,
                onValueChange = { state.dOther = it },
                maxValue = maxAmount,
            ),
        newRegimeNote =
            stringResource(
                if (state.salaried) R.string.tax_new_regime_note else R.string.tax_new_regime_note_non_salaried,
            ),
    )
}
