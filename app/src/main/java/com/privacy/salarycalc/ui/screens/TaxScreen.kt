package com.privacy.salarycalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.logic.TaxCalculator
import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.TaxDeductions
import com.privacy.salarycalc.model.TaxResult
import com.privacy.salarycalc.ui.buildTaxSummary
import com.privacy.salarycalc.ui.components.AdaptiveTwoPane
import com.privacy.salarycalc.ui.components.AmountField
import com.privacy.salarycalc.ui.components.CardShape
import com.privacy.salarycalc.ui.components.ChipChooser
import com.privacy.salarycalc.ui.components.DropdownSelector
import com.privacy.salarycalc.ui.components.ExpandableSectionCard
import com.privacy.salarycalc.ui.components.LabeledSwitch
import com.privacy.salarycalc.ui.components.ResultRow
import com.privacy.salarycalc.ui.components.SectionCard
import com.privacy.salarycalc.ui.components.SegmentedSelector
import com.privacy.salarycalc.ui.components.SummaryActions
import com.privacy.salarycalc.ui.formatDecimal
import com.privacy.salarycalc.ui.formatInr
import com.privacy.salarycalc.ui.state.CalculatorState
import com.privacy.salarycalc.ui.toAmount

@Composable
fun TaxScreen(state: CalculatorState, modifier: Modifier = Modifier) {
    val gross = state.income.toAmount()
    // Employee PF comes from the Salary tab's CTC/basic split so 80C agrees across tabs.
    val employeePf = SalaryCalculator.employeePf(
        annualCtc = state.ctc.toAmount(),
        basicPercentOfCtc = state.basicPercent / 100.0,
        pfCappedAt15k = state.pfCapped
    )
    val deductions = TaxDeductions(
        nps80CCD2 = state.dNps2.toAmount(),
        section80C = state.d80c.toAmount() + if (state.pfIn80c) employeePf else 0.0,
        section80D = state.d80d.toAmount(),
        nps80CCD1B = state.dNps1b.toAmount(),
        homeLoanInterest = state.dHome.toAmount(),
        hraExemption = state.dHra.toAmount(),
        otherDeductions = state.dOther.toAmount()
    )
    val otherRegime = if (state.regime == Regime.NEW) Regime.OLD else Regime.NEW

    val selectedRes = remember(
        gross, state.regime, state.fy, state.ageBand, deductions, state.salaried, state.proTax
    ) {
        TaxCalculator.calculate(
            grossIncome = gross,
            regime = state.regime,
            financialYear = state.fy,
            ageBand = state.ageBand,
            deductions = deductions,
            salaried = state.salaried,
            professionalTax = state.proTax.toAmount()
        )
    }
    val otherRes = remember(
        gross, otherRegime, state.fy, state.ageBand, deductions, state.salaried, state.proTax
    ) {
        TaxCalculator.calculate(
            grossIncome = gross,
            regime = otherRegime,
            financialYear = state.fy,
            ageBand = state.ageBand,
            deductions = deductions,
            salaried = state.salaried,
            professionalTax = state.proTax.toAmount()
        )
    }
    val hasIncome = gross > 0
    val summary = remember(selectedRes) { buildTaxSummary(selectedRes) }

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            SectionCard(title = "Financial year & regime") {
                DropdownSelector(
                    label = "Financial year",
                    options = FinancialYear.entries,
                    selected = state.fy,
                    onSelected = { state.fy = it },
                    optionLabel = { "FY ${it.label}  (AY ${it.assessmentYear})" }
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
            }

            SectionCard(title = "Income details") {
                AmountField(
                    label = "Annual income (gross salary)",
                    value = state.income,
                    onValueChange = { state.income = it },
                    supporting = "Total salary income before deductions"
                )
                Spacer(Modifier.height(8.dp))
                LabeledSwitch(
                    label = "Salaried (standard deduction applies)",
                    checked = state.salaried,
                    onCheckedChange = { state.salaried = it }
                )
                AnimatedVisibility(visible = state.salaried) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            label = "Professional tax (annual)",
                            value = state.proTax,
                            onValueChange = { state.proTax = it },
                            supporting = "State-specific, often ₹2,400/year. Deductible from taxable salary."
                        )
                    }
                }
                AnimatedVisibility(visible = state.regime == Regime.OLD) {
                    Column {
                        Spacer(Modifier.height(4.dp))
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

            ExpandableSectionCard(title = "Deductions", initiallyExpanded = true) {
                AmountField(
                    "Employer NPS 80CCD(2)", state.dNps2, { state.dNps2 = it },
                    supporting = "Employer's NPS contribution — allowed in BOTH regimes"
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
                                "PPF, ELSS, life insurance, tuition, home-loan principal… Employee PF is added automatically"
                            else
                                "Enter your total eligible 80C (including employee PF if you prefer)"
                        )
                        Spacer(Modifier.height(4.dp))
                        LabeledSwitch(
                            label = "Include employee PF in 80C",
                            description = if (employeePf > 0)
                                "Adds ${formatInr(employeePf)} employee PF from the Salary tab CTC; 80C total is capped at ₹1,50,000"
                            else
                                "Uses employee PF from the Salary tab CTC (enter a CTC there to include it); 80C total is capped at ₹1,50,000",
                            checked = state.pfIn80c,
                            onCheckedChange = { state.pfIn80c = it }
                        )
                        Spacer(Modifier.height(8.dp))
                        val cap80DLabel = if (state.ageBand == AgeBand.BELOW_60) "₹25,000" else "₹50,000"
                        AmountField(
                            label = "Section 80D (health insurance, max $cap80DLabel)",
                            value = state.d80d,
                            onValueChange = { state.d80d = it },
                            supporting = "For self, spouse and children only. Parents' premiums have a separate cap and aren't included in this estimate."
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField("NPS 80CCD(1B) (max ₹50,000)", state.dNps1b, { state.dNps1b = it })
                        Spacer(Modifier.height(8.dp))
                        AmountField("Home loan interest (max ₹2,00,000)", state.dHome, { state.dHome = it })
                        Spacer(Modifier.height(8.dp))
                        AmountField("HRA exemption", state.dHra, { state.dHra = it })
                        Spacer(Modifier.height(8.dp))
                        AmountField("Other (80E, 80G, 80TTA...)", state.dOther, { state.dOther = it })
                    }
                }
                AnimatedVisibility(visible = state.regime == Regime.NEW) {
                    Text(
                        "Under the New Regime, most deductions don't apply — only employer " +
                            "NPS 80CCD(2) above is allowed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        results = {
            AnimatedVisibility(visible = hasIncome) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    RegimeDetailCard(selectedRes)
                    OtherRegimeLine(selected = selectedRes, other = otherRes)
                    SectionCard(title = "Share estimate") {
                        SummaryActions(summary = summary)
                    }
                    Text(
                        "FY ${state.fy.label} (AY ${state.fy.assessmentYear}). Includes 4% cess, 87A " +
                            "rebate and surcharge with marginal relief at the ₹50L/₹1Cr/₹2Cr/₹5Cr " +
                            "thresholds. Estimator only — not tax advice.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            if (!hasIncome) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "Enter your annual income to see the tax for the selected regime.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    )
}

@Composable
private fun RegimeDetailCard(r: TaxResult) {
    SectionCard(title = "${r.regime.label} — detailed") {
        ResultRow("Gross income", formatInr(r.grossIncome))
        ResultRow("Total deductions", "- " + formatInr(r.totalDeductions))
        ResultRow("Taxable income", formatInr(r.taxableIncome), emphasize = true)
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
        ResultRow("Tax before rebate", formatInr(r.taxBeforeRebate))
        if (r.rebate87A > 0) ResultRow("Rebate u/s 87A", "- " + formatInr(r.rebate87A))
        if (r.surcharge > 0) ResultRow("Surcharge", formatInr(r.surcharge))
        ResultRow("Health & education cess", formatInr(r.cess))
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
        ResultRow("Total tax (annual)", formatInr(r.totalTax), emphasize = true)
        ResultRow("Per month", formatInr(r.monthlyTax))
        Spacer(Modifier.height(4.dp))
        Text(
            "Effective rate: ${formatDecimal(r.effectiveRate, 2)}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OtherRegimeLine(selected: TaxResult, other: TaxResult) {
    val diff = other.totalTax - selected.totalTax
    val verdict = when {
        diff > 0 -> "${formatInr(diff)} more than your selected regime"
        diff < 0 -> "${formatInr(-diff)} less — it would save you money"
        else -> "the same as your selected regime"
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
                "${other.regime.label}: ${formatInr(other.totalTax)} / year",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "That's $verdict. Switch the selector above to see its full breakup.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
