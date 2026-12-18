package com.privacy.salarycalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privacy.salarycalc.logic.HraCalculator
import com.privacy.salarycalc.logic.InputLimits
import com.privacy.salarycalc.logic.Section80CTracker
import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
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
import com.privacy.salarycalc.ui.state.CalculatorProjections
import com.privacy.salarycalc.ui.state.CalculatorState
import com.privacy.salarycalc.ui.theme.LocalSalaryCalcColors
import com.privacy.salarycalc.ui.toAmount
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

    val selectedRes = CalculatorProjections.taxResult(state)
    val otherRes = CalculatorProjections.taxResult(
        state,
        grossIncome = gross,
        regime = otherRegime
    )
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
                    supporting = "Total salary income before deductions",
                    maxValue = maxAmount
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
                            supporting = "State-specific, often ₹2,400/year (max ₹2,500). Deductible from taxable salary.",
                            maxValue = InputLimits.PROFESSIONAL_TAX_MAX
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                AmountField(
                    label = "Basic salary (for 80CCD(2) cap)",
                    value = state.taxBasic,
                    onValueChange = { state.taxBasic = it },
                    supporting = if (salaryBasic > 0.0)
                        "Used to cap employer NPS at 14% (New) / 10% (Old) of basic. " +
                            "Leave blank to use the Salary tab basic (${formatInr(salaryBasic)})."
                    else
                        "Enter basic salary to cap employer NPS at 14% (New) / 10% (Old) of basic.",
                    maxValue = maxAmount
                )
                if (salaryBasic > 0.0) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { state.taxBasic = salaryBasic.roundToLong().toString() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Use basic from Salary tab (${formatInr(salaryBasic)})")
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
                    supporting = "Employer's NPS contribution — allowed in BOTH regimes. " +
                        if (npsBasic > 0.0) {
                            "Max ${formatInr(maxEmployerNps)} (" +
                                "${if (state.regime == Regime.NEW) "14%" else "10%"} of basic)."
                        } else {
                            "Enter basic salary above to set the " +
                                "${if (state.regime == Regime.NEW) "14%" else "10%"} cap."
                        },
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
                                    "Employee PF ${formatInr(employeePf)} is added automatically; " +
                                    "80C total is capped at ₹1,50,000 (max entry ${formatInr(max80C)})"
                            else
                                "Enter your total eligible 80C (max ₹1,50,000)",
                            maxValue = max80C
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
                            supporting = if (salaryHra > 0.0)
                                "Cannot exceed HRA received (${formatInr(salaryHra)})"
                            else
                                "Capped at actual HRA received once the Salary tab CTC is entered",
                            maxValue = maxHraExemption
                        )
                        Spacer(Modifier.height(8.dp))
                        AmountField(
                            "Other (80E, 80G, 80TTA...)", state.dOther, { state.dOther = it },
                            maxValue = maxAmount
                        )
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

            AnimatedVisibility(visible = state.regime == Regime.OLD) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    HraCalculatorCard(
                        state = state,
                        salaryBasic = salaryBasic,
                        salaryHra = salaryHra
                    )
                    Section80CTrackerCard(state = state, employeePf = employeePf)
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
private fun HraCalculatorCard(
    state: CalculatorState,
    salaryBasic: Double,
    salaryHra: Double
) {
    val rentPaid = state.hraRent.toAmount()
    val basicSalary = state.hraBasic.toAmount()
    val hraReceived = state.hraReceived.toAmount()
    val breakdown = remember(rentPaid, basicSalary, hraReceived, state.hraMetro) {
        HraCalculator.breakdown(
            rentPaid = rentPaid,
            basicSalary = basicSalary,
            hraReceived = hraReceived,
            metro = state.hraMetro
        )
    }
    val hasInputs = rentPaid > 0 && basicSalary > 0
    ExpandableSectionCard(
        title = "HRA exemption calculator",
        subtitle = if (hasInputs) {
            "Estimated exemption ${formatInr(breakdown.exemption)} · tap to adjust"
        } else {
            "Work out your exempt HRA · tap to open"
        }
    ) {
        Text(
            "Annual amounts. Exemption is the lowest of actual HRA received, 50% " +
                "(metro) or 40% (non-metro) of basic, and rent paid minus 10% of basic.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        AmountField(
            label = "Rent paid (annual)",
            value = state.hraRent,
            onValueChange = { state.hraRent = it },
            maxValue = InputLimits.MAX_ANNUAL_AMOUNT
        )
        Spacer(Modifier.height(8.dp))
        AmountField(
            label = "Basic salary (annual)",
            value = state.hraBasic,
            onValueChange = { state.hraBasic = it },
            supporting = "Basic + dearness allowance, if any",
            maxValue = InputLimits.MAX_ANNUAL_AMOUNT
        )
        Spacer(Modifier.height(8.dp))
        AmountField(
            label = "HRA received (annual)",
            value = state.hraReceived,
            onValueChange = { state.hraReceived = it },
            supporting = "The HRA component in your salary",
            maxValue = InputLimits.MAX_ANNUAL_AMOUNT
        )
        if (salaryBasic > 0) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    state.hraBasic = salaryBasic.roundToLong().toString()
                    state.hraReceived = salaryHra.roundToLong().toString()
                    state.hraMetro = state.metro
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Fill basic & HRA from Salary tab")
            }
        }
        Spacer(Modifier.height(4.dp))
        LabeledSwitch(
            label = "Metro city",
            description = "50% of basic (metro) vs 40% (non-metro)",
            checked = state.hraMetro,
            onCheckedChange = { state.hraMetro = it }
        )
        if (hasInputs) {
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
            ResultRow("Actual HRA received", formatInr(breakdown.actualHraReceived))
            ResultRow(
                if (state.hraMetro) "50% of basic (metro)" else "40% of basic (non-metro)",
                formatInr(breakdown.percentOfBasic)
            )
            ResultRow("Rent paid - 10% of basic", formatInr(breakdown.rentMinusTenPercentOfBasic))
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
            ResultRow(
                "Exempt HRA (lowest of the three)",
                formatInr(breakdown.exemption),
                emphasize = true,
                valueColor = LocalSalaryCalcColors.current.positive
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val cap = CalculatorProjections.hraExemptionInputCap(state)
                    val applied = minOf(breakdown.exemption, cap)
                    state.dHra = applied.roundToLong().toString()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = breakdown.exemption > 0
            ) {
                Text("Use ${formatInr(breakdown.exemption)} as HRA exemption")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "This updates the HRA exemption field under Deductions above.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Section80CTrackerCard(state: CalculatorState, employeePf: Double) {
    val cap80C = InputLimits.section80CCap(state.fy)
    val ppf = state.c80Ppf.toAmount()
    val elss = state.c80Elss.toAmount()
    val life = state.c80Life.toAmount()
    val tuition = state.c80Tuition.toAmount()
    val homePrincipal = state.c80HomePrincipal.toAmount()
    val other = state.c80Other.toAmount()
    val summary = remember(
        employeePf, state.pfIn80c, ppf, elss, life, tuition, homePrincipal, other, cap80C
    ) {
        Section80CTracker.summarize(
            employeePf = employeePf,
            includeEmployeePf = state.pfIn80c,
            ppf = ppf,
            elss = elss,
            lifeInsurance = life,
            tuitionFees = tuition,
            homeLoanPrincipal = homePrincipal,
            other = other,
            cap = cap80C
        )
    }
    val capPercent = if (summary.cap > 0) summary.eligible / summary.cap * 100.0 else 0.0
    ExpandableSectionCard(
        title = "80C tracker",
        subtitle = if (summary.total > 0) {
            "${formatInr(summary.total)} of ${formatInr(summary.cap)} · tap to adjust"
        } else {
            "Track PPF, ELSS, EPF and more · tap to open"
        }
    ) {
        Text(
            "Add up your 80C investments and see how much of the ${formatInr(summary.cap)} " +
                "cap you've used. Employee PF comes from the Salary tab CTC.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        ResultRow(
            "Employee PF from Salary tab",
            if (state.pfIn80c) formatInr(employeePf)
            else "${formatInr(employeePf)} (excluded — turn on Include employee PF in 80C)"
        )
        Spacer(Modifier.height(8.dp))
        AmountField("PPF (annual)", state.c80Ppf, { state.c80Ppf = it }, maxValue = cap80C)
        Spacer(Modifier.height(8.dp))
        AmountField("ELSS (annual)", state.c80Elss, { state.c80Elss = it }, maxValue = cap80C)
        Spacer(Modifier.height(8.dp))
        AmountField(
            "Life insurance premium (annual)", state.c80Life, { state.c80Life = it },
            maxValue = cap80C
        )
        Spacer(Modifier.height(8.dp))
        AmountField(
            "Tuition fees (annual)", state.c80Tuition, { state.c80Tuition = it },
            maxValue = cap80C
        )
        Spacer(Modifier.height(8.dp))
        AmountField(
            "Home loan principal (annual)", state.c80HomePrincipal, { state.c80HomePrincipal = it },
            supporting = "Principal repaid; interest is claimed separately under 24(b)",
            maxValue = cap80C
        )
        Spacer(Modifier.height(8.dp))
        AmountField(
            "Other 80C (NSC, SCSS, Sukanya Samriddhi...)", state.c80Other, { state.c80Other = it },
            maxValue = cap80C
        )
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
        ResultRow("Total 80C investments", formatInr(summary.total), emphasize = true)
        ResultRow(
            if (summary.withinCap) "Remaining room in cap" else "Over the cap by",
            formatInr(if (summary.withinCap) summary.remaining else summary.overCap),
            valueColor = if (summary.withinCap) LocalSalaryCalcColors.current.positive
            else MaterialTheme.colorScheme.error
        )
        ResultRow("Eligible (capped)", formatInr(summary.eligible))
        Spacer(Modifier.height(4.dp))
        Text(
            "${formatDecimal(capPercent, 0)}% of the ${formatInr(summary.cap)} cap used",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val value = if (state.pfIn80c) summary.nonEmployeePfTotal else summary.total
                val capped = minOf(value, CalculatorProjections.section80CInputCap(state))
                state.d80c = capped.roundToLong().toString()
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = summary.total > 0
        ) {
            Text("Use total as 80C")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (state.pfIn80c) {
                "Employee PF is added automatically, so Use total as 80C puts your other 80C " +
                    "items (up to the remaining cap) into the Section 80C field above."
            } else {
                "Puts the tracker total (up to the ₹1,50,000 cap) into the Section 80C field above."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RegimeDetailCard(r: TaxResult) {
    SectionCard(title = "${r.regime.label} — detailed") {
        ResultRow("Gross income", formatInr(r.grossIncome))
        if (r.nps80CCD2Applied > 0.0) {
            ResultRow("Employer NPS 80CCD(2) applied", formatInr(r.nps80CCD2Applied))
        }
        if (r.section80CApplied > 0.0) {
            ResultRow("Section 80C applied (capped)", formatInr(r.section80CApplied))
        }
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
