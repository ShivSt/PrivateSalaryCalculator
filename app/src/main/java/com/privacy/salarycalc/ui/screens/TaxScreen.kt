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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privacy.salarycalc.logic.TaxCalculator
import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.TaxDeductions
import com.privacy.salarycalc.model.TaxResult
import com.privacy.salarycalc.ui.components.AdaptiveScreen
import com.privacy.salarycalc.ui.components.AmountField
import com.privacy.salarycalc.ui.components.CardShape
import com.privacy.salarycalc.ui.components.ChipChooser
import com.privacy.salarycalc.ui.components.DropdownSelector
import com.privacy.salarycalc.ui.components.ExpandableSectionCard
import com.privacy.salarycalc.ui.components.LabeledSwitch
import com.privacy.salarycalc.ui.components.ResultRow
import com.privacy.salarycalc.ui.components.SectionCard
import com.privacy.salarycalc.ui.components.SegmentedSelector
import com.privacy.salarycalc.ui.formatInr
import com.privacy.salarycalc.ui.theme.PositiveGreen
import com.privacy.salarycalc.ui.toAmount

@Composable
fun TaxScreen(modifier: Modifier = Modifier) {
    var income by rememberSaveable { mutableStateOf("") }
    var salaried by rememberSaveable { mutableStateOf(true) }
    var fy by rememberSaveable { mutableStateOf(FinancialYear.latest) }
    var regime by rememberSaveable { mutableStateOf(Regime.NEW) }
    var ageBand by rememberSaveable { mutableStateOf(AgeBand.BELOW_60) }
    var proTax by rememberSaveable { mutableStateOf("2400") }

    var dNps2 by rememberSaveable { mutableStateOf("") } // 80CCD(2) — both regimes
    var d80c by rememberSaveable { mutableStateOf("") }
    var d80d by rememberSaveable { mutableStateOf("") }
    var dNps1b by rememberSaveable { mutableStateOf("") }
    var dHome by rememberSaveable { mutableStateOf("") }
    var dHra by rememberSaveable { mutableStateOf("") }
    var dOther by rememberSaveable { mutableStateOf("") }

    val gross = income.toAmount()
    val deductions = TaxDeductions(
        nps80CCD2 = dNps2.toAmount(),
        section80C = d80c.toAmount(),
        section80D = d80d.toAmount(),
        nps80CCD1B = dNps1b.toAmount(),
        homeLoanInterest = dHome.toAmount(),
        hraExemption = dHra.toAmount(),
        otherDeductions = dOther.toAmount()
    )
    val otherRegime = if (regime == Regime.NEW) Regime.OLD else Regime.NEW

    val selectedRes = remember(gross, regime, fy, ageBand, deductions, salaried, proTax) {
        TaxCalculator.calculate(
            grossIncome = gross,
            regime = regime,
            financialYear = fy,
            ageBand = ageBand,
            deductions = deductions,
            salaried = salaried,
            professionalTax = proTax.toAmount()
        )
    }
    val otherRes = remember(gross, otherRegime, fy, ageBand, deductions, salaried, proTax) {
        TaxCalculator.calculate(
            grossIncome = gross,
            regime = otherRegime,
            financialYear = fy,
            ageBand = ageBand,
            deductions = deductions,
            salaried = salaried,
            professionalTax = proTax.toAmount()
        )
    }
    val hasIncome = gross > 0

    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = "Financial year & regime") {
            DropdownSelector(
                label = "Financial year",
                options = FinancialYear.entries,
                selected = fy,
                onSelected = { fy = it },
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
                selected = regime,
                onSelected = { regime = it },
                label = { it.label }
            )
        }

        SectionCard(title = "Income details") {
            AmountField(
                label = "Annual income (gross salary)",
                value = income,
                onValueChange = { income = it },
                supporting = "Total salary income before deductions"
            )
            Spacer(Modifier.height(8.dp))
            LabeledSwitch(
                label = "Salaried (standard deduction applies)",
                checked = salaried,
                onCheckedChange = { salaried = it }
            )
            AnimatedVisibility(visible = salaried) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    AmountField(
                        label = "Professional tax (annual)",
                        value = proTax,
                        onValueChange = { proTax = it },
                        supporting = "State-specific, often ₹2,400/year. Deductible from taxable salary."
                    )
                }
            }
            AnimatedVisibility(visible = regime == Regime.OLD) {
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
                        selected = ageBand,
                        onSelected = { ageBand = it },
                        label = { it.label }
                    )
                }
            }
        }

        ExpandableSectionCard(title = "Deductions", initiallyExpanded = true) {
            AmountField(
                "Employer NPS 80CCD(2)", dNps2, { dNps2 = it },
                supporting = "Employer's NPS contribution — allowed in BOTH regimes"
            )
            AnimatedVisibility(visible = regime == Regime.OLD) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    AmountField(
                        "Section 80C (max ₹1,50,000)", d80c, { d80c = it },
                        supporting = "Total eligible 80C (include EPF, PPF, ELSS, etc.)"
                    )
                    Spacer(Modifier.height(8.dp))
                    AmountField("Section 80D (health insurance)", d80d, { d80d = it })
                    Spacer(Modifier.height(8.dp))
                    AmountField("NPS 80CCD(1B) (max ₹50,000)", dNps1b, { dNps1b = it })
                    Spacer(Modifier.height(8.dp))
                    AmountField("Home loan interest (max ₹2,00,000)", dHome, { dHome = it })
                    Spacer(Modifier.height(8.dp))
                    AmountField("HRA exemption", dHra, { dHra = it })
                    Spacer(Modifier.height(8.dp))
                    AmountField("Other (80E, 80G, 80TTA...)", dOther, { dOther = it })
                }
            }
            AnimatedVisibility(visible = regime == Regime.NEW) {
                Text(
                    "Under the New Regime, most deductions don't apply — only employer " +
                        "NPS 80CCD(2) above is allowed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        AnimatedVisibility(visible = hasIncome) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                RegimeDetailCard(selectedRes)
                OtherRegimeLine(selected = selectedRes, other = otherRes)
                Text(
                    "FY ${fy.label} (AY ${fy.assessmentYear}). Includes 4% cess and 87A " +
                        "rebate. Surcharge marginal relief near ₹50L/₹1Cr is not applied. " +
                        "Estimator only — not tax advice.",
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
        ResultRow("Total tax (annual)", formatInr(r.totalTax), emphasize = true, valueColor = PositiveGreen)
        ResultRow("Per month", formatInr(r.monthlyTax))
        Spacer(Modifier.height(4.dp))
        Text(
            "Effective rate: ${"%.2f".format(r.effectiveRate)}%",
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
