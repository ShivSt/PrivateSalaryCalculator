package com.privacy.salarycalc.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privacy.salarycalc.logic.InputLimits
import com.privacy.salarycalc.logic.OfferComparer
import com.privacy.salarycalc.logic.OfferComparison
import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.ui.components.AdaptiveTwoPane
import com.privacy.salarycalc.ui.components.AmountField
import com.privacy.salarycalc.ui.components.ExpandableSectionCard
import com.privacy.salarycalc.ui.components.LabeledSwitch
import com.privacy.salarycalc.ui.components.ResultRow
import com.privacy.salarycalc.ui.components.SectionCard
import com.privacy.salarycalc.ui.components.SegmentedSelector
import com.privacy.salarycalc.ui.components.StatTile
import com.privacy.salarycalc.ui.formatInr
import com.privacy.salarycalc.ui.state.OfferProfileState
import com.privacy.salarycalc.ui.theme.LocalSalaryCalcColors
import com.privacy.salarycalc.ui.toAmount

/**
 * Side-by-side job-offer comparison (issue #23). Two in-memory profiles (CTC, basic %,
 * regime, metro, deductions) are evaluated with the same salary/tax engine as the main
 * calculator. Nothing is written to disk.
 */
@Composable
fun CompareScreen(modifier: Modifier = Modifier) {
    val offerA = rememberSaveable(saver = OfferProfileState.saver()) { OfferProfileState() }
    val offerB = rememberSaveable(saver = OfferProfileState.saver()) { OfferProfileState() }
    val profileA = offerA.toOfferProfile()
    val profileB = offerB.toOfferProfile()
    val hasBothOffers = profileA.annualCtc > 0 && profileB.annualCtc > 0
    val comparison = remember(profileA, profileB) { OfferComparer.compare(profileA, profileB) }

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            OfferEditorCard(title = "Offer A", state = offerA)
            OfferEditorCard(title = "Offer B", state = offerB)
        },
        results = {
            if (hasBothOffers) {
                ComparisonCard(comparison)
            } else {
                SectionCard(title = "Side-by-side comparison") {
                    Text(
                        "Enter an annual CTC for both Offer A and Offer B to compare their " +
                            "monthly and annual in-hand pay and income tax.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
                    offerA.reset()
                    offerB.reset()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Reset both offers")
            }
            Text(
                "Both offers stay in memory only — nothing is saved to disk or backups.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    )
}

@Composable
private fun OfferEditorCard(title: String, state: OfferProfileState) {
    val fy = FinancialYear.latest
    val ctc = state.ctc.toAmount()
    val basic = ctc * (state.basicPercent / 100.0)
    val employeePf = SalaryCalculator.employeePf(
        annualCtc = ctc,
        basicPercentOfCtc = state.basicPercent / 100.0,
        pfCappedAt15k = false
    )
    val salaryHra = basic * if (state.metro) 0.50 else 0.40
    val max80C = InputLimits.section80CInputCap(
        employeePf = employeePf,
        includeEmployeePf = true,
        financialYear = fy
    )
    val max80D = InputLimits.section80DCap(AgeBand.BELOW_60, fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(fy)
    val maxHra = if (salaryHra > 0.0) salaryHra else InputLimits.MAX_ANNUAL_AMOUNT

    SectionCard(title = title) {
        AmountField(
            label = "Annual CTC (Cost to Company)",
            value = state.ctc,
            onValueChange = { state.ctc = it },
            supporting = "Total annual package for this offer",
            maxValue = InputLimits.MAX_ANNUAL_AMOUNT
        )
        Spacer(Modifier.height(10.dp))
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
        Spacer(Modifier.height(6.dp))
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
        LabeledSwitch(
            label = "Metro city",
            description = "HRA is 50% of basic (metro) vs 40% (non-metro)",
            checked = state.metro,
            onCheckedChange = { state.metro = it }
        )
        ExpandableSectionCard(
            title = "Deductions",
            subtitle = if (state.regime == Regime.OLD) {
                "Old-regime deductions · tap to open"
            } else {
                "New Regime · Old-regime deductions don't apply"
            }
        ) {
            AnimatedVisibility(visible = state.regime == Regime.OLD) {
                Column {
                    AmountField(
                        label = "Section 80C (excluding employee PF)",
                        value = state.d80c,
                        onValueChange = { state.d80c = it },
                        supporting = "PPF, ELSS, life insurance… Employee PF " +
                            "${formatInr(employeePf)} is added automatically; 80C total is " +
                            "capped at ₹1,50,000 (max entry ${formatInr(max80C)})",
                        maxValue = max80C
                    )
                    Spacer(Modifier.height(8.dp))
                    AmountField(
                        "Section 80D (max ₹25,000)", state.d80d, { state.d80d = it },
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
                            "Capped at actual HRA received once you enter CTC",
                        maxValue = maxHra
                    )
                    Spacer(Modifier.height(8.dp))
                    AmountField(
                        "Other deductions (80E, 80G, 80TTA...)", state.dOther,
                        { state.dOther = it },
                        maxValue = InputLimits.MAX_ANNUAL_AMOUNT
                    )
                }
            }
            AnimatedVisibility(visible = state.regime == Regime.NEW) {
                Text(
                    "No itemised deductions under the New Regime — only the standard " +
                        "deduction is applied automatically. Old-regime fields (80C, 80D, " +
                        "NPS 80CCD(1B), home-loan interest, HRA exemption) are hidden and " +
                        "not used in the calculation. Switch to Old Regime to enter them.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ComparisonCard(comparison: OfferComparison) {
    val a = comparison.offerA.result
    val b = comparison.offerB.result
    val diffAnnual = comparison.annualInHandDifference
    val diffMonthly = comparison.monthlyInHandDifference
    val diffTax = comparison.annualTaxDifference
    val verdict = when {
        diffAnnual > 0 -> "Offer B leaves ${formatInr(diffAnnual)} more per year " +
            "(${formatInr(diffMonthly)}/month) in hand than Offer A."
        diffAnnual < 0 -> "Offer A leaves ${formatInr(-diffAnnual)} more per year " +
            "(${formatInr(-diffMonthly)}/month) in hand than Offer B."
        else -> "Both offers give the same estimated take-home."
    }
    val diffColor = when {
        diffAnnual > 0 -> LocalSalaryCalcColors.current.positive
        diffAnnual < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    SectionCard(title = "Side-by-side comparison") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = "OFFER A MONTHLY",
                value = formatInr(a.monthlyInHand),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "OFFER B MONTHLY",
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
        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.surfaceVariant)
        ResultRow("Offer A — annual in-hand", formatInr(a.annualInHand))
        ResultRow("Offer B — annual in-hand", formatInr(b.annualInHand))
        ResultRow("Offer A — income tax (annual)", formatInr(a.incomeTax))
        ResultRow("Offer B — income tax (annual)", formatInr(b.incomeTax))
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
        ResultRow("Monthly in-hand difference (B - A)", signedInr(diffMonthly), emphasize = true)
        ResultRow("Annual in-hand difference (B - A)", signedInr(diffAnnual), emphasize = true, valueColor = diffColor)
        ResultRow("Annual tax difference (B - A)", signedInr(diffTax), emphasize = true)
        Spacer(Modifier.height(8.dp))
        Text(
            "Uses the same financial year, PF settings and ₹2,400/year professional tax as " +
                "the main calculator; Old-regime deductions apply only when that offer is on " +
                "the Old Regime. Estimates only — not tax advice.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun signedInr(value: Double): String = when {
    value > 0 -> "+ " + formatInr(value)
    value < 0 -> "- " + formatInr(-value)
    else -> formatInr(0.0)
}
