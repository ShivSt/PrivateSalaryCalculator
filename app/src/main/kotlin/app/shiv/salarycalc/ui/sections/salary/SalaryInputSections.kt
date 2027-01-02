// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.sections.salary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.ChipChooser
import app.shiv.salarycalc.ui.components.ExpandableSectionCard
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.fields.AgeBandChooser
import app.shiv.salarycalc.ui.components.fields.BasicPercentSlider
import app.shiv.salarycalc.ui.components.fields.DeductionAmount
import app.shiv.salarycalc.ui.components.fields.DeductionsSection
import app.shiv.salarycalc.ui.components.fields.MetroCitySwitch
import app.shiv.salarycalc.ui.components.fields.PfIn80CToggle
import app.shiv.salarycalc.ui.components.fields.RegimeSelector
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.toAmountOrNull
import kotlin.math.roundToInt

private val ctcPresets: List<Pair<Int, Double>> =
    listOf(
        R.string.salary_preset_12l to 1_200_000.0,
        R.string.salary_preset_20l to 2_000_000.0,
        R.string.salary_preset_30l to 3_000_000.0,
        R.string.salary_preset_50l to 5_000_000.0,
    )

@Composable
fun SalaryInputSections(state: CalculatorState) {
    val inputs = CalculatorProjections.salaryInputs(state)
    val result = remember(inputs) { SalaryCalculator.calculate(inputs) }
    val maxAmount = InputLimits.MAX_ANNUAL_AMOUNT
    val max80C = CalculatorProjections.section80CInputCap(state)
    val max80D = InputLimits.section80DCap(state.ageBand, state.fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(state.fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(state.fy)
    val maxEmployerNps = CalculatorProjections.salaryEmployerNpsCap(state)
    val maxHraExemption = CalculatorProjections.hraExemptionInputCap(state)
    val employerNpsRatePercent = CalculatorProjections.employerNpsRatePercent(state)
    val salaryCfg = TaxData.config(state.fy).salary
    val pfRatePercent = (salaryCfg.pfRate * 100).roundToInt()
    val metroLabel =
        stringResource(
            if (state.metro) R.string.salary_metro else R.string.salary_non_metro,
        )
    SectionCard(title = stringResource(R.string.your_ctc_title)) {
        AmountField(
            label = stringResource(R.string.salary_ctc_label),
            value = state.ctc,
            onValueChange = { state.ctc = it },
            maxValue = maxAmount,
        )
        Spacer(Modifier.height(Spacing.StandardGap))
        Text(
            stringResource(R.string.salary_quick_presets),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.SmallGap))
        ChipChooser(
            options = ctcPresets,
            selected =
                ctcPresets.firstOrNull { (_, amount) ->
                    state.ctc.toAmountOrNull() == amount
                },
            onSelected = { (_, amount) -> state.ctc = amount.toLong().toString() },
            label = { stringResource(it.first) },
        )
        Spacer(Modifier.height(Spacing.Xxl))
        RegimeSelector(
            selected = state.regime,
            onSelected = { state.regime = it },
        )
        AnimatedVisibility(visible = state.regime == Regime.OLD) {
            Column {
                Spacer(Modifier.height(Spacing.MediumGap))
                AgeBandChooser(
                    selected = state.ageBand,
                    onSelected = { state.ageBand = it },
                )
            }
        }
    }

    ExpandableSectionCard(
        title = stringResource(R.string.salary_assumptions_title),
        subtitle =
            stringResource(
                R.string.salary_assumptions_subtitle,
                state.basicPercent.toInt(),
                metroLabel,
            ),
    ) {
        BasicPercentSlider(
            value = state.basicPercent,
            onValueChange = { state.basicPercent = it },
        )
        MetroCitySwitch(
            checked = state.metro,
            onCheckedChange = { state.metro = it },
            financialYear = state.fy,
        )
        LabeledSwitch(
            label =
                stringResource(
                    R.string.salary_pf_cap_label,
                    formatInr(salaryCfg.pfWageCeiling),
                ),
            description =
                stringResource(
                    R.string.salary_pf_cap_desc,
                    formatInr(salaryCfg.pfMonthlyAtCeiling),
                    pfRatePercent,
                ),
            checked = state.pfCapped,
            onCheckedChange = { state.pfCapped = it },
        )
        LabeledSwitch(
            label = stringResource(R.string.salary_gratuity_label),
            description =
                stringResource(
                    R.string.salary_gratuity_desc,
                    formatDecimal(salaryCfg.gratuityRate * 100, 2),
                ),
            checked = state.gratuity,
            onCheckedChange = { state.gratuity = it },
        )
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

    DeductionsSection(
        title = stringResource(R.string.deductions_title),
        initiallyExpanded = true,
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
                label =
                    if (state.pfIn80c) {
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
                    if (state.pfIn80c) {
                        stringResource(
                            R.string.supporting_80c_with_pf,
                            formatInr(result.employeePf),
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
                    stringResource(
                        R.string.desc_pf_in_80c_salary,
                        formatInr(result.employeePf),
                        formatInr(InputLimits.section80CCap(state.fy)),
                    ),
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
                    if (result.hra > 0.0) {
                        stringResource(
                            R.string.supporting_hra_with_hra,
                            formatInr(result.hra),
                        )
                    } else {
                        stringResource(R.string.supporting_hra_unknown_salary)
                    },
                maxValue = maxHraExemption,
            ),
        otherDeductions =
            DeductionAmount(
                label = stringResource(R.string.label_other_deductions_salary),
                value = state.dOther,
                onValueChange = { state.dOther = it },
                maxValue = maxAmount,
            ),
        newRegimeNote = stringResource(R.string.salary_new_regime_note),
    )
}
