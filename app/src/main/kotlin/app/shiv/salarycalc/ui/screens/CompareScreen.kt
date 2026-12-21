package app.shiv.salarycalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.OfferComparer
import app.shiv.salarycalc.logic.OfferComparison
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.buildCompareSummary
import app.shiv.salarycalc.ui.components.AdaptiveTwoPane
import app.shiv.salarycalc.ui.components.AmountField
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
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.state.OfferProfileState
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.toAmount
import kotlin.math.roundToInt

/**
 * Side-by-side job-offer comparison (issue #23). Two in-memory profiles (CTC, basic %,
 * regime, metro, deductions) are evaluated with the same salary/tax engine and the same
 * shared assumptions as the main calculator (#103, #105). Nothing is written to disk.
 */
@Composable
fun CompareScreen(calculatorState: CalculatorState, modifier: Modifier = Modifier) {
    val assumptions = CalculatorProjections.salaryAssumptions(calculatorState)
    val offerA = rememberSaveable(saver = OfferProfileState.saver()) { OfferProfileState() }
    val offerB = rememberSaveable(saver = OfferProfileState.saver()) { OfferProfileState() }
    val profileA = offerA.toOfferProfile(assumptions)
    val profileB = offerB.toOfferProfile(assumptions)
    val hasBothOffers = profileA.annualCtc > 0 && profileB.annualCtc > 0
    val comparison = remember(profileA, profileB, assumptions) {
        OfferComparer.compare(profileA, profileB, assumptions)
    }
    val context = LocalContext.current
    val summary = remember(context, comparison) { buildCompareSummary(context, comparison) }
    val hapticReset = rememberHapticClick {
        offerA.reset()
        offerB.reset()
    }
    val resetTooltip = stringResource(R.string.tooltip_reset_offers)

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            CompareAssumptionsCard(assumptions)
            OfferEditorCard(
                title = stringResource(R.string.compare_offer_a),
                state = offerA,
                assumptions = assumptions
            )
            OfferEditorCard(
                title = stringResource(R.string.compare_offer_b),
                state = offerB,
                assumptions = assumptions
            )
        },
        results = {
            if (hasBothOffers) {
                ComparisonCard(comparison)
                SectionCard(title = stringResource(R.string.compare_share_summary_title)) {
                    SummaryActions(summary = summary)
                }
            } else {
                SectionCard(title = stringResource(R.string.compare_side_by_side_title)) {
                    Text(
                        stringResource(R.string.compare_empty_prompt),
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
                    Text(stringResource(R.string.compare_reset_button))
                }
            }
            Text(
                stringResource(R.string.compare_memory_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    )
}

@Composable
private fun OfferEditorCard(
    title: String,
    state: OfferProfileState,
    assumptions: SalaryAssumptions
) {
    val fy = assumptions.financialYear
    val ctc = state.ctc.toAmount()
    val basic = ctc * (state.basicPercent / 100.0)
    val employeePf = SalaryCalculator.employeePf(
        annualCtc = ctc,
        basicPercentOfCtc = state.basicPercent / 100.0,
        pfCappedAt15k = assumptions.pfCappedAt15k,
        financialYear = fy
    )
    val salaryCfg = TaxData.config(fy).salary
    val salaryHra = basic *
        if (state.metro) salaryCfg.hraMetroPercent else salaryCfg.hraNonMetroPercent
    val max80C = InputLimits.section80CInputCap(
        employeePf = employeePf,
        includeEmployeePf = assumptions.includeEmployeePfIn80C,
        financialYear = fy
    )
    val max80D = InputLimits.section80DCap(assumptions.ageBand, fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(fy)
    val maxHra = if (salaryHra > 0.0) salaryHra else InputLimits.MAX_ANNUAL_AMOUNT
    val maxEmployerNps = InputLimits.employerNpsCap(basic, state.regime, fy)
    val employerNpsRatePercent = CalculatorProjections.employerNpsRatePercent(
        assumptions.financialYear,
        state.regime
    )

    SectionCard(title = title) {
        AmountField(
            label = stringResource(R.string.salary_ctc_label),
            value = state.ctc,
            onValueChange = { state.ctc = it },
            supporting = stringResource(R.string.compare_ctc_supporting),
            maxValue = InputLimits.MAX_ANNUAL_AMOUNT
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.salary_basic_percent, state.basicPercent.toInt()),
            style = MaterialTheme.typography.bodyLarge
        )
        Slider(
            value = state.basicPercent,
            onValueChange = { state.basicPercent = it },
            valueRange = 30f..60f,
            steps = 5
        )
        Spacer(Modifier.height(6.dp))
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
        ExpandableSectionCard(
            title = stringResource(R.string.deductions_title),
            subtitle = stringResource(
                if (state.regime == Regime.OLD) R.string.compare_deductions_subtitle_old
                else R.string.compare_deductions_subtitle_new
            )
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
                    Spacer(Modifier.height(8.dp))
                    AmountField(
                        label = stringResource(R.string.label_80c_excluding_pf),
                        value = state.d80c,
                        onValueChange = { state.d80c = it },
                        supporting = stringResource(
                            R.string.compare_80c_supporting,
                            formatInr(employeePf),
                            formatInr(max80C),
                            formatInr(InputLimits.section80CCap(fy))
                        ),
                        maxValue = max80C
                    )
                    Spacer(Modifier.height(8.dp))
                    AmountField(
                        stringResource(R.string.label_80d, formatInr(max80D)),
                        state.d80d,
                        { state.d80d = it },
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
                        supporting = if (salaryHra > 0.0) {
                            stringResource(
                                R.string.supporting_hra_with_hra,
                                formatInr(salaryHra)
                            )
                        } else {
                            stringResource(R.string.supporting_hra_unknown_salary)
                        },
                        maxValue = maxHra
                    )
                    Spacer(Modifier.height(8.dp))
                    AmountField(
                        stringResource(R.string.label_other_deductions_salary),
                        state.dOther,
                        { state.dOther = it },
                        maxValue = InputLimits.MAX_ANNUAL_AMOUNT
                    )
                }
            }
            AnimatedVisibility(visible = state.regime == Regime.NEW) {
                Text(
                    stringResource(R.string.compare_new_regime_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompareAssumptionsCard(assumptions: SalaryAssumptions) {
    val salaryCfg = TaxData.config(assumptions.financialYear).salary
    ExpandableSectionCard(
        title = stringResource(R.string.compare_assumptions_title),
        subtitle = stringResource(R.string.compare_assumptions_subtitle)
    ) {
        AssumptionRow(
            stringResource(R.string.label_financial_year),
            stringResource(R.string.fy_option_short, assumptions.financialYear.label)
        )
        AssumptionRow(
            stringResource(
                R.string.salary_pf_cap_label,
                formatInr(salaryCfg.pfWageCeiling)
            ),
            onOff(assumptions.pfCappedAt15k)
        )
        AssumptionRow(
            stringResource(R.string.salary_gratuity_label),
            onOff(assumptions.includeGratuity)
        )
        AssumptionRow(
            stringResource(R.string.professional_tax_annual_label),
            formatInr(assumptions.professionalTaxAnnual)
        )
        AssumptionRow(
            stringResource(R.string.label_pf_in_80c),
            onOff(assumptions.includeEmployeePfIn80C)
        )
        AssumptionRow(
            stringResource(R.string.label_age_group),
            assumptions.ageBand.displayLabel()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.compare_assumptions_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AssumptionRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun onOff(value: Boolean): String =
    stringResource(if (value) R.string.value_on else R.string.value_off)

@Composable
private fun ComparisonCard(comparison: OfferComparison) {
    val a = comparison.offerA.result
    val b = comparison.offerB.result
    val diffAnnual = comparison.annualInHandDifference
    val diffMonthly = comparison.monthlyInHandDifference
    val diffTax = comparison.annualTaxDifference
    val verdict = when {
        diffAnnual > 0 -> stringResource(
            R.string.compare_verdict_b_more,
            formatInr(diffAnnual),
            formatInr(diffMonthly)
        )
        diffAnnual < 0 -> stringResource(
            R.string.compare_verdict_a_more,
            formatInr(-diffAnnual),
            formatInr(-diffMonthly)
        )
        else -> stringResource(R.string.compare_verdict_same)
    }
    val diffColor = when {
        diffAnnual > 0 -> LocalSalaryCalcColors.current.positive
        diffAnnual < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    SectionCard(title = stringResource(R.string.compare_side_by_side_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = stringResource(R.string.compare_tile_a_monthly),
                value = formatInr(a.monthlyInHand),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.compare_tile_b_monthly),
                value = formatInr(b.monthlyInHand),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            verdict,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = diffColor
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(
            Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )
        ResultRow(
            stringResource(R.string.compare_row_a_annual),
            formatInr(a.annualInHand)
        )
        ResultRow(
            stringResource(R.string.compare_row_b_annual),
            formatInr(b.annualInHand)
        )
        ResultRow(
            stringResource(R.string.compare_row_a_tax),
            formatInr(a.incomeTax)
        )
        ResultRow(
            stringResource(R.string.compare_row_b_tax),
            formatInr(b.incomeTax)
        )
        HorizontalDivider(
            Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )
        ResultRow(
            stringResource(R.string.compare_row_monthly_diff),
            signedInr(diffMonthly),
            emphasize = true
        )
        ResultRow(
            stringResource(R.string.compare_row_annual_diff),
            signedInr(diffAnnual),
            emphasize = true,
            valueColor = diffColor
        )
        ResultRow(
            stringResource(R.string.compare_row_tax_diff),
            signedInr(diffTax),
            emphasize = true
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.compare_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun signedInr(value: Double): String = when {
    value > 0 -> stringResource(R.string.value_positive, formatInr(value))
    value < 0 -> stringResource(R.string.value_negative, formatInr(-value))
    else -> formatInr(0.0)
}
