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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.SalaryInputs
import com.privacy.salarycalc.model.TaxDeductions
import com.privacy.salarycalc.ui.components.AdaptiveScreen
import com.privacy.salarycalc.ui.components.AmountField
import com.privacy.salarycalc.ui.components.ChipChooser
import com.privacy.salarycalc.ui.components.DropdownSelector
import com.privacy.salarycalc.ui.components.ExpandableSectionCard
import com.privacy.salarycalc.ui.components.LabeledSwitch
import com.privacy.salarycalc.ui.components.ResultRow
import com.privacy.salarycalc.ui.components.SectionCard
import com.privacy.salarycalc.ui.components.SegmentedSelector
import com.privacy.salarycalc.ui.components.StatTile
import com.privacy.salarycalc.ui.formatInr
import com.privacy.salarycalc.ui.theme.DeductionRed
import com.privacy.salarycalc.ui.theme.PositiveGreen
import com.privacy.salarycalc.ui.toAmount

@Composable
fun SalaryScreen(modifier: Modifier = Modifier) {
    var ctc by rememberSaveable { mutableStateOf("") }
    var basicPercent by rememberSaveable { mutableFloatStateOf(50f) }
    var metro by rememberSaveable { mutableStateOf(true) }
    var pfCapped by rememberSaveable { mutableStateOf(false) }
    var gratuity by rememberSaveable { mutableStateOf(false) }
    var proTax by rememberSaveable { mutableStateOf("2400") }
    var employerNps by rememberSaveable { mutableStateOf("") }
    var fy by rememberSaveable { mutableStateOf(FinancialYear.latest) }
    var regime by rememberSaveable { mutableStateOf(Regime.NEW) }
    var ageBand by rememberSaveable { mutableStateOf(AgeBand.BELOW_60) }
    var pfIn80c by rememberSaveable { mutableStateOf(true) }

    var d80c by rememberSaveable { mutableStateOf("") }
    var d80d by rememberSaveable { mutableStateOf("") }
    var dNps1b by rememberSaveable { mutableStateOf("") }
    var dHome by rememberSaveable { mutableStateOf("") }
    var dHra by rememberSaveable { mutableStateOf("") }
    var dOther by rememberSaveable { mutableStateOf("") }

    val inputs = SalaryInputs(
        annualCtc = ctc.toAmount(),
        basicPercentOfCtc = basicPercent / 100.0,
        metro = metro,
        pfCappedAt15k = pfCapped,
        includeGratuity = gratuity,
        professionalTaxAnnual = proTax.toAmount(),
        employerNps80CCD2 = employerNps.toAmount(),
        financialYear = fy,
        regime = regime,
        ageBand = ageBand,
        includeEmployeePfIn80C = pfIn80c,
        deductions = TaxDeductions(
            section80C = d80c.toAmount(),
            section80D = d80d.toAmount(),
            nps80CCD1B = dNps1b.toAmount(),
            homeLoanInterest = dHome.toAmount(),
            hraExemption = dHra.toAmount(),
            otherDeductions = dOther.toAmount()
        )
    )
    val result = remember(inputs) { SalaryCalculator.calculate(inputs) }
    val hasCtc = inputs.annualCtc > 0

    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = "Your CTC") {
            AmountField(
                label = "Annual CTC (Cost to Company)",
                value = ctc,
                onValueChange = { ctc = it },
                supporting = "Enter your total annual package"
            )
            Spacer(Modifier.height(14.dp))
            DropdownSelector(
                label = "Financial year",
                options = FinancialYear.entries,
                selected = fy,
                onSelected = { fy = it },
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
                selected = regime,
                onSelected = { regime = it },
                label = { it.label }
            )
            AnimatedVisibility(visible = regime == Regime.OLD) {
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
                        selected = ageBand,
                        onSelected = { ageBand = it },
                        label = { it.label }
                    )
                }
            }
        }

        ExpandableSectionCard(
            title = "Assumptions",
            subtitle = "Basic ${basicPercent.toInt()}%, ${if (metro) "metro" else "non-metro"} · tap to adjust"
        ) {
            Text(
                "Basic salary: ${basicPercent.toInt()}% of CTC",
                style = MaterialTheme.typography.bodyLarge
            )
            Slider(
                value = basicPercent,
                onValueChange = { basicPercent = it },
                valueRange = 30f..60f,
                steps = 5
            )
            LabeledSwitch(
                label = "Metro city",
                description = "HRA is 50% of basic (metro) vs 40% (non-metro)",
                checked = metro,
                onCheckedChange = { metro = it }
            )
            LabeledSwitch(
                label = "Cap PF at ₹15,000 basic",
                description = "Statutory minimum ₹1,800/month instead of 12% of full basic",
                checked = pfCapped,
                onCheckedChange = { pfCapped = it }
            )
            LabeledSwitch(
                label = "Include gratuity in CTC",
                description = "4.81% of basic",
                checked = gratuity,
                onCheckedChange = { gratuity = it }
            )
            Spacer(Modifier.height(8.dp))
            AmountField(
                label = "Professional tax (annual)",
                value = proTax,
                onValueChange = { proTax = it },
                supporting = "State-specific, often ₹2,400/year. Deductible from taxable salary."
            )
        }

        ExpandableSectionCard(title = "Deductions", initiallyExpanded = true) {
            AmountField(
                label = "Employer NPS 80CCD(2) (annual)",
                value = employerNps,
                onValueChange = { employerNps = it },
                supporting = "Opt-in employer NPS — part of CTC, tax-free up to " +
                    (if (regime == Regime.NEW) "14%" else "10%") + " of basic"
            )
            AnimatedVisibility(visible = regime == Regime.OLD) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    AmountField(
                        label = if (pfIn80c) "Section 80C (excluding employee PF)"
                        else "Section 80C (max ₹1,50,000)",
                        value = d80c,
                        onValueChange = { d80c = it },
                        supporting = if (pfIn80c)
                            "PPF, ELSS, life insurance, tuition, home-loan principal… Employee PF is added automatically"
                        else
                            "Enter your total eligible 80C (including employee PF if you prefer)"
                    )
                    Spacer(Modifier.height(4.dp))
                    LabeledSwitch(
                        label = "Include employee PF in 80C",
                        description = "Adds ${formatInr(result.employeePf)} employee PF; 80C total is capped at ₹1,50,000",
                        checked = pfIn80c,
                        onCheckedChange = { pfIn80c = it }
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
                    AmountField("Other deductions (80E, 80G, 80TTA...)", dOther, { dOther = it })
                }
            }
            AnimatedVisibility(visible = regime == Regime.NEW) {
                Text(
                    "Under the New Regime, only employer NPS 80CCD(2) is deductible.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        if (hasCtc) {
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

            if (result.structureClamped) {
                Text(
                    "⚠ Basic % is too high for this CTC — lower it for a realistic split.",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeductionRed,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            SectionCard(title = "Salary structure (annual)") {
                ResultRow("Cost to Company (CTC)", formatInr(result.annualCtc), emphasize = true)
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                ResultRow("Basic salary", formatInr(result.basic))
                ResultRow("HRA", formatInr(result.hra))
                ResultRow("Special allowance", formatInr(result.specialAllowance))
                ResultRow("Employer PF", formatInr(result.employerPf))
                ResultRow("Gratuity", formatInr(result.gratuity))
                if (result.employerNps > 0) ResultRow("Employer NPS 80CCD(2)", formatInr(result.employerNps))
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                ResultRow("Gross salary", formatInr(result.grossSalary), emphasize = true, valueColor = PositiveGreen)
            }

            SectionCard(title = "Deductions (annual)") {
                ResultRow("Employee PF", "- " + formatInr(result.employeePf), valueColor = DeductionRed)
                ResultRow("Professional tax", "- " + formatInr(result.professionalTax), valueColor = DeductionRed)
                ResultRow("Income tax (TDS)", "- " + formatInr(result.incomeTax), valueColor = DeductionRed)
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                ResultRow("Total deductions", "- " + formatInr(result.totalDeductions), emphasize = true, valueColor = DeductionRed)
            }

            SectionCard(title = "Take-home") {
                ResultRow("Annual in-hand", formatInr(result.annualInHand), emphasize = true, valueColor = PositiveGreen)
                ResultRow("Monthly in-hand", formatInr(result.monthlyInHand), emphasize = true, valueColor = PositiveGreen)
                Spacer(Modifier.height(8.dp))
                Text(
                    buildString {
                        append("Income tax under the ${regime.label} for FY ${fy.label}. ")
                        append("Effective tax rate on gross: ${"%.1f".format(result.tax.effectiveRate)}%.")
                        if (result.nps80CCD2Applied > 0) {
                            append(" Employer NPS deduction applied: ${formatInr(result.nps80CCD2Applied)}.")
                        }
                        if (regime == Regime.OLD && pfIn80c && result.employeePf > 0) {
                            append(" Employee PF of ${formatInr(result.employeePf)} is included in 80C.")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
}
