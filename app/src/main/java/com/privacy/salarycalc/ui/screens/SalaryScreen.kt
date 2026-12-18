package com.privacy.salarycalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privacy.salarycalc.logic.InputLimits
import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.ui.buildSalarySummary
import com.privacy.salarycalc.ui.components.AdaptiveTwoPane
import com.privacy.salarycalc.ui.components.AmountField
import com.privacy.salarycalc.ui.components.ChipChooser
import com.privacy.salarycalc.ui.components.DropdownSelector
import com.privacy.salarycalc.ui.components.ExpandableSectionCard
import com.privacy.salarycalc.ui.components.LabeledSwitch
import com.privacy.salarycalc.ui.components.ResultRow
import com.privacy.salarycalc.ui.components.SectionCard
import com.privacy.salarycalc.ui.components.SegmentedSelector
import com.privacy.salarycalc.ui.components.StatTile
import com.privacy.salarycalc.ui.components.SummaryActions
import com.privacy.salarycalc.ui.formatDecimal
import com.privacy.salarycalc.ui.formatInr
import com.privacy.salarycalc.ui.state.CalculatorProjections
import com.privacy.salarycalc.ui.state.CalculatorState
import com.privacy.salarycalc.ui.theme.LocalSalaryCalcColors
import com.privacy.salarycalc.ui.toAmount
import com.privacy.salarycalc.ui.toAmountOrNull

private val ctcPresets = listOf(
    "₹12L" to 1_200_000.0,
    "₹20L" to 2_000_000.0,
    "₹30L" to 3_000_000.0,
    "₹50L" to 5_000_000.0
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
    val summary = remember(inputs, result) { buildSalarySummary(inputs, result) }
    val moneyColors = LocalSalaryCalcColors.current
    // Issue #24: switch the structure/deductions cards between annual and monthly figures.
    var monthlyView by rememberSaveable { mutableStateOf(false) }
    val periodDivisor = if (monthlyView) 12.0 else 1.0
    val periodLabel = if (monthlyView) "monthly" else "annual"

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            SectionCard(title = "Your CTC") {
                AmountField(
                    label = "Annual CTC (Cost to Company)",
                    value = state.ctc,
                    onValueChange = { state.ctc = it },
                    supporting = "Enter your total annual package",
                    maxValue = maxAmount
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Quick CTC presets",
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
                    label = { it.first }
                )
                Spacer(Modifier.height(14.dp))
                DropdownSelector(
                    label = "Financial year",
                    options = FinancialYear.entries,
                    selected = state.fy,
                    onSelected = { state.fy = it },
                    optionLabel = { "FY ${it.label}" }
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "Tax regime",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                SegmentedSelector(
                    options = listOf(Regime.NEW, Regime.OLD),
                    selected = state.regime,
                    onSelected = { state.regime = it },
                    label = { it.label }
                )
                AnimatedVisibility(visible = state.regime == Regime.OLD) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Age group",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        ChipChooser(
                            options = AgeBand.entries,
                            selected = state.ageBand,
                            onSelected = { state.ageBand = it },
                            label = { it.label }
                        )
                    }
                }
            }

            ExpandableSectionCard(
                title = "Assumptions",
                subtitle = "Basic ${state.basicPercent.toInt()}%, ${if (state.metro) "metro" else "non-metro"} · tap to adjust"
            ) {
                Text(
                    "Basic salary: ${state.basicPercent.toInt()}% of CTC",
                    style = MaterialTheme.typography.bodyLarge
                )
                Slider(
                    value = state.basicPercent,
                    onValueChange = { state.basicPercent = it },
                    valueRange = 30f..60f,
                    steps = 5
                )
                LabeledSwitch(
                    label = "Metro city",
                    description = "HRA is 50% of basic (metro) vs 40% (non-metro)",
                    checked = state.metro,
                    onCheckedChange = { state.metro = it }
                )
                LabeledSwitch(
                    label = "Cap PF at ₹15,000 basic",
                    description = "Statutory minimum ₹1,800/month instead of 12% of full basic",
                    checked = state.pfCapped,
                    onCheckedChange = { state.pfCapped = it }
                )
                LabeledSwitch(
                    label = "Include gratuity in CTC",
                    description = "4.81% of basic",
                    checked = state.gratuity,
                    onCheckedChange = { state.gratuity = it }
                )
                Spacer(Modifier.height(8.dp))
                AmountField(
                    label = "Professional tax (annual)",
                    value = state.proTax,
                    onValueChange = { state.proTax = it },
                    supporting = "State-specific, often ₹2,400/year (max ₹2,500). Deductible from taxable salary.",
                    maxValue = InputLimits.PROFESSIONAL_TAX_MAX
                )
            }

            ExpandableSectionCard(title = "Deductions", initiallyExpanded = true) {
                AmountField(
                    label = "Employer NPS 80CCD(2) (annual)",
                    value = state.employerNps,
                    onValueChange = { state.employerNps = it },
                    supporting = "Opt-in employer NPS — part of CTC, tax-free up to " +
                        (if (state.regime == Regime.NEW) "14%" else "10%") +
                        " of basic (max ${formatInr(maxEmployerNps)})",
                    maxValue = maxEmployerNps
                )
                AnimatedVisibility(visible = state.regime == Regime.OLD) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        AmountField(
                            label = if (state.pfIn80c) "Section 80C (excluding employee PF)"
                            else "Section 80C (max ₹1,50,000)",
                            value = state.d80c,
                            onValueChange = { state.d80c = it },
                            supporting = if (state.pfIn80c)
                                "PPF, ELSS, life insurance, tuition, home-loan principal. " +
                                    "Employee PF ${formatInr(result.employeePf)} is added automatically; " +
                                    "80C total is capped at ₹1,50,000 (max entry ${formatInr(max80C)})"
                            else
                                "Enter your total eligible 80C (max ₹1,50,000)",
                            maxValue = max80C
                        )
                        Spacer(Modifier.height(4.dp))
                        LabeledSwitch(
                            label = "Include employee PF in 80C",
                            description = "Adds ${formatInr(result.employeePf)} employee PF; 80C total is capped at ₹1,50,000",
                            checked = state.pfIn80c,
                            onCheckedChange = { state.pfIn80c = it }
                        )
                        Spacer(Modifier.height(8.dp))
                        val cap80DLabel = if (state.ageBand == AgeBand.BELOW_60) "₹25,000" else "₹50,000"
                        AmountField(
                            label = "Section 80D (health insurance, max $cap80DLabel)",
                            value = state.d80d,
                            onValueChange = { state.d80d = it },
                            supporting = "For self, spouse and children only. Parents' premiums have a separate cap and aren't included in this estimate.",
                            maxValue = max80D
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            "NPS 80CCD(1B) (max ₹50,000)", state.dNps1b, { state.dNps1b = it },
                            maxValue = max80CCD1B
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            "Home loan interest (max ₹2,00,000)", state.dHome, { state.dHome = it },
                            maxValue = maxHomeLoan
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            "HRA exemption", state.dHra, { state.dHra = it },
                            supporting = if (result.hra > 0.0)
                                "Cannot exceed HRA received (${formatInr(result.hra)})"
                            else
                                "Capped at actual HRA received once you enter CTC",
                            maxValue = maxHraExemption
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            "Other deductions (80E, 80G, 80TTA...)", state.dOther, { state.dOther = it },
                            maxValue = maxAmount
                        )
                    }
                }
                AnimatedVisibility(visible = state.regime == Regime.NEW) {
                    Text(
                        "Under the New Regime, only employer NPS 80CCD(2) is deductible.",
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
                    SectionCard(title = "This salary split doesn't fit") {
                        Text(
                            "Basic salary plus HRA is more than the cash salary left after " +
                                "employer PF, gratuity and employer NPS. Lower the basic % or " +
                                "reduce gratuity / employer NPS to see a valid breakdown.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            label = "MONTHLY TAKE-HOME",
                            value = formatInr(result.monthlyInHand),
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "ANNUAL IN-HAND",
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
                        label = { if (it) "Monthly breakdown" else "Annual breakdown" }
                    )

                    SectionCard(title = "Salary structure ($periodLabel)") {
                        ResultRow("Cost to Company (CTC)", formatInr(result.annualCtc / periodDivisor), emphasize = true)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                        ResultRow("Basic salary", formatInr(result.basic / periodDivisor))
                        ResultRow("HRA", formatInr(result.hra / periodDivisor))
                        ResultRow("Special allowance", formatInr(result.specialAllowance / periodDivisor))
                        ResultRow("Employer PF", formatInr(result.employerPf / periodDivisor))
                        ResultRow("Gratuity", formatInr(result.gratuity / periodDivisor))
                        if (result.employerNps > 0) ResultRow("Employer NPS 80CCD(2)", formatInr(result.employerNps / periodDivisor))
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                        ResultRow("Gross salary", formatInr(result.grossSalary / periodDivisor), emphasize = true, valueColor = moneyColors.positive)
                    }

                    SectionCard(title = "Deductions ($periodLabel)") {
                        ResultRow("Employee PF", "- " + formatInr(result.employeePf / periodDivisor), valueColor = moneyColors.deduction)
                        ResultRow("Professional tax", "- " + formatInr(result.professionalTax / periodDivisor), valueColor = moneyColors.deduction)
                        ResultRow("Income tax (TDS)", "- " + formatInr(result.incomeTax / periodDivisor), valueColor = MaterialTheme.colorScheme.error)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                        ResultRow("Total deductions", "- " + formatInr(result.totalDeductions / periodDivisor), emphasize = true, valueColor = moneyColors.deduction)
                    }

                    if (state.regime == Regime.OLD || result.employerNps > 0.0) {
                        SectionCard(title = "Tax deductions ($periodLabel)") {
                            if (result.employerNps > 0.0) {
                                ResultRow(
                                    "Employer NPS 80CCD(2) applied",
                                    formatInr(result.nps80CCD2Applied / periodDivisor)
                                )
                                if (result.employerNps > result.nps80CCD2Applied) {
                                    ResultRow(
                                        "Employer NPS above cap (taxable)",
                                        formatInr((result.employerNps - result.nps80CCD2Applied) / periodDivisor),
                                        valueColor = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (state.regime == Regime.OLD) {
                                ResultRow(
                                    "Section 80C applied (capped)",
                                    formatInr(result.tax.section80CApplied / periodDivisor)
                                )
                                if (state.pfIn80c && result.employeePf > 0.0) {
                                    ResultRow(
                                        "Employee PF counted toward 80C",
                                        formatInr(
                                            minOf(result.employeePf, InputLimits.section80CCap(state.fy)) /
                                                periodDivisor
                                        )
                                    )
                                }
                            }
                        }
                    }

                    SectionCard(title = "Take-home") {
                        ResultRow("Annual in-hand", formatInr(result.annualInHand), emphasize = true, valueColor = moneyColors.positive)
                        ResultRow("Monthly in-hand", formatInr(result.monthlyInHand), emphasize = true, valueColor = moneyColors.positive)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            buildString {
                                append("Income tax under the ${state.regime.label} for FY ${state.fy.label}. ")
                                append("Effective tax rate on gross: ${formatDecimal(result.tax.effectiveRate)}%.")
                                if (result.employerNps > 0.0) {
                                    append(" Employer NPS deduction applied: ${formatInr(result.nps80CCD2Applied)}.")
                                    val excess = result.employerNps - result.nps80CCD2Applied
                                    if (excess > 0.0) {
                                        append(" ${formatInr(excess)} above the cap is taxable.")
                                    }
                                }
                                if (state.regime == Regime.OLD) {
                                    val cap80C = InputLimits.section80CCap(state.fy)
                                    if (state.pfIn80c && result.employeePf > 0.0) {
                                        append(
                                            " Employee PF of ${formatInr(result.employeePf)} is counted toward " +
                                                "80C; 80C deduction applied: ${formatInr(result.tax.section80CApplied)} " +
                                                "(capped at ${formatInr(cap80C)})."
                                        )
                                    } else if (result.tax.section80CApplied > 0.0) {
                                        append(
                                            " Section 80C deduction applied: " +
                                                "${formatInr(result.tax.section80CApplied)} " +
                                                "(capped at ${formatInr(cap80C)})."
                                        )
                                    }
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SectionCard(title = "Share estimate") {
                        SummaryActions(summary = summary)
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "Enter your annual CTC to see the full breakdown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
    val otherName = if (otherRegime == Regime.NEW) "New regime" else "Old regime"
    val (headline, detail) = when {
        otherTax < selectedTax -> {
            "$otherName would save ${formatInr(selectedTax - otherTax)}/year" to
                "Switching from ${selectedRegime.label} to ${otherRegime.label} lowers your estimated annual tax."
        }
        otherTax > selectedTax -> {
            "You're on the cheaper regime" to
                "$otherName would cost ${formatInr(otherTax - selectedTax)}/year more."
        }
        else -> {
            "Both regimes cost the same" to
                "There's no estimated tax difference with the inputs entered."
        }
    }
    val note = "Old-regime comparison uses the deductions currently entered" +
        if (selectedRegime == Regime.NEW) ". Switch to Old Regime to add or change them." else "."

    SectionCard(title = "Regime check") {
        ResultRow("${selectedRegime.label} (selected)", formatInr(selectedTax))
        ResultRow("${otherRegime.label} (comparison)", formatInr(otherTax))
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
