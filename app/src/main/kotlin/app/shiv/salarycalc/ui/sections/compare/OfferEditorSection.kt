// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.compare

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.fields.BasicPercentSlider
import app.shiv.salarycalc.ui.components.fields.DeductionAmount
import app.shiv.salarycalc.ui.components.fields.DeductionsSection
import app.shiv.salarycalc.ui.components.fields.MetroCitySwitch
import app.shiv.salarycalc.ui.components.fields.RegimeSelector
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.OfferProfileState
import app.shiv.salarycalc.ui.toAmount

@Composable
fun OfferEditorSection(
    title: String,
    state: OfferProfileState,
    assumptions: SalaryAssumptions,
) {
    val fy = assumptions.financialYear
    val ctc = state.ctc.toAmount()
    val basic = ctc * (state.basicPercent / 100.0)
    val employeePf =
        SalaryCalculator.employeePf(
            annualCtc = ctc,
            basicPercentOfCtc = state.basicPercent / 100.0,
            pfCappedAt15k = assumptions.pfCappedAt15k,
            financialYear = fy,
        )
    val salaryCfg = TaxData.config(fy).salary
    val salaryHra =
        basic *
            if (state.metro) salaryCfg.hraMetroPercent else salaryCfg.hraNonMetroPercent
    val max80C =
        InputLimits.section80CInputCap(
            employeePf = employeePf,
            includeEmployeePf = assumptions.includeEmployeePfIn80C,
            financialYear = fy,
        )
    val max80D = InputLimits.section80DCap(assumptions.ageBand, fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(fy)
    val maxHra = if (salaryHra > 0.0) salaryHra else InputLimits.MAX_ANNUAL_AMOUNT
    val maxEmployerNps = InputLimits.employerNpsCap(basic, state.regime, fy)
    val employerNpsRatePercent =
        CalculatorProjections.employerNpsRatePercent(
            assumptions.financialYear,
            state.regime,
        )

    SectionCard(title = title) {
        AmountField(
            label = stringResource(R.string.salary_ctc_label),
            value = state.ctc,
            onValueChange = { state.ctc = it },
            supporting = stringResource(R.string.compare_ctc_supporting),
            maxValue = InputLimits.MAX_ANNUAL_AMOUNT,
        )
        Spacer(Modifier.height(10.dp))
        BasicPercentSlider(
            value = state.basicPercent,
            onValueChange = { state.basicPercent = it },
        )
        Spacer(Modifier.height(6.dp))
        RegimeSelector(
            selected = state.regime,
            onSelected = { state.regime = it },
        )
        MetroCitySwitch(
            checked = state.metro,
            onCheckedChange = { state.metro = it },
            financialYear = fy,
        )
        DeductionsSection(
            title = stringResource(R.string.deductions_title),
            subtitle =
                stringResource(
                    if (state.regime == Regime.OLD) {
                        R.string.compare_deductions_subtitle_old
                    } else {
                        R.string.compare_deductions_subtitle_new
                    },
                ),
            regime = state.regime,
            employerNps =
                DeductionAmount(
                    label = stringResource(R.string.salary_employer_nps_label),
                    value = state.employerNps,
                    onValueChange = { state.employerNps = it },
                    supporting =
                        stringResource(
                            R.string.salary_employer_nps_supporting,
                            employerNpsRatePercent,
                            formatInr(maxEmployerNps),
                        ),
                    maxValue = maxEmployerNps,
                ),
            section80C =
                DeductionAmount(
                    label = stringResource(R.string.label_80c_excluding_pf),
                    value = state.d80c,
                    onValueChange = { state.d80c = it },
                    supporting =
                        stringResource(
                            R.string.compare_80c_supporting,
                            formatInr(employeePf),
                            formatInr(max80C),
                            formatInr(InputLimits.section80CCap(fy)),
                        ),
                    maxValue = max80C,
                ),
            section80D =
                DeductionAmount(
                    label = stringResource(R.string.label_80d, formatInr(max80D)),
                    value = state.d80d,
                    onValueChange = { state.d80d = it },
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
                            stringResource(R.string.supporting_hra_unknown_salary)
                        },
                    maxValue = maxHra,
                ),
            otherDeductions =
                DeductionAmount(
                    label = stringResource(R.string.label_other_deductions_salary),
                    value = state.dOther,
                    onValueChange = { state.dOther = it },
                    maxValue = InputLimits.MAX_ANNUAL_AMOUNT,
                ),
            newRegimeNote = stringResource(R.string.compare_new_regime_note),
        )
    }
}
