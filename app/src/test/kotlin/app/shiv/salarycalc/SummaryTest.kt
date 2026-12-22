// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.shiv.salarycalc.logic.OfferComparer
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.OfferProfile
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.SalaryInputs
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.buildCompareSummary
import app.shiv.salarycalc.ui.buildSalarySummary
import app.shiv.salarycalc.ui.buildTaxSummary
import app.shiv.salarycalc.ui.formatInr
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SummaryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun salarySummary_includesKeyFiguresAndDisclaimer() {
        val inputs = SalaryInputs(annualCtc = 2_000_000.0, regime = Regime.NEW)
        val result = SalaryCalculator.calculate(inputs)
        val summary = buildSalarySummary(context, inputs, result)

        assertTrue(summary.contains("Salary estimate"))
        assertTrue(summary.contains("New Regime"))
        assertTrue(summary.contains("Annual CTC: ${formatInr(2_000_000.0)}"))
        assertTrue(summary.contains("Annual in-hand: ${formatInr(result.annualInHand)}"))
        assertTrue(summary.contains("Monthly in-hand: ${formatInr(result.monthlyInHand)}"))
        assertTrue(summary.contains("Employee PF: ${formatInr(result.employeePf)}"))
        assertTrue(summary.contains("Income tax (TDS): ${formatInr(result.incomeTax)}"))
        assertTrue(summary.contains("not tax advice"))
    }

    @Test
    fun taxSummary_includesBreakupAndOnlyApplicableConditionalLines() {
        val result = TaxCalculator.calculate(2_000_000.0, Regime.NEW)
        val summary = buildTaxSummary(context, result)

        assertTrue(summary.contains("Income tax estimate"))
        assertTrue(summary.contains("New Regime"))
        assertTrue(summary.contains("Gross income: ${formatInr(2_000_000.0)}"))
        assertTrue(summary.contains("Taxable income: ${formatInr(result.taxableIncome)}"))
        assertTrue(summary.contains("Total tax (annual): ${formatInr(result.totalTax)}"))
        assertTrue(summary.contains("Per month: ${formatInr(result.monthlyTax)}"))
        assertTrue(summary.contains("not tax advice"))
        // No rebate or surcharge applies at this income, so those lines are omitted.
        assertFalse(summary.contains("Rebate u/s 87A"))
        assertFalse(summary.contains("Surcharge:"))

        val surchargeResult = TaxCalculator.calculate(10_075_000.0, Regime.NEW)
        val withSurcharge = buildTaxSummary(context, surchargeResult)
        assertTrue(withSurcharge.contains("Surcharge: ${formatInr(surchargeResult.surcharge)}"))
    }

    @Test
    fun compareSummary_includesInputsResultsVerdictDifferencesAndDisclaimer() {
        val offerA =
            OfferProfile(
                annualCtc = 1_200_000.0,
                basicPercentOfCtc = 0.50,
                regime = Regime.NEW,
                metro = true,
            )
        val offerB =
            OfferProfile(
                annualCtc = 1_800_000.0,
                basicPercentOfCtc = 0.40,
                regime = Regime.OLD,
                metro = false,
                employerNps80CCD2 = 50_000.0,
                deductions =
                    TaxDeductions(
                        section80C = 100_000.0,
                        section80D = 25_000.0,
                        nps80CCD1B = 50_000.0,
                        homeLoanInterest = 200_000.0,
                        hraExemption = 60_000.0,
                        otherDeductions = 10_000.0,
                    ),
            )
        val comparison = OfferComparer.compare(offerA, offerB, SalaryAssumptions())
        val resultA = comparison.offerA.result
        val resultB = comparison.offerB.result
        val summary = buildCompareSummary(context, comparison)

        assertTrue(summary.contains("Offer comparison — FY ${FinancialYear.latest.label}"))
        assertTrue(summary.contains("Offer A\n"))
        assertTrue(summary.contains("Offer B\n"))

        // Both offers' key inputs.
        assertTrue(summary.contains("Annual CTC: ${formatInr(1_200_000.0)}"))
        assertTrue(summary.contains("Annual CTC: ${formatInr(1_800_000.0)}"))
        assertTrue(summary.contains("Basic salary: 50% of CTC"))
        assertTrue(summary.contains("Basic salary: 40% of CTC"))
        assertTrue(summary.contains("Tax regime: New Regime"))
        assertTrue(summary.contains("Tax regime: Old Regime"))
        assertTrue(summary.contains("City: Metro"))
        assertTrue(summary.contains("City: Non-metro"))
        assertTrue(summary.contains("Employer NPS 80CCD(2): ${formatInr(50_000.0)}"))
        assertTrue(summary.contains("Section 80C: ${formatInr(100_000.0)}"))
        assertTrue(summary.contains("Section 80D: ${formatInr(25_000.0)}"))
        assertTrue(summary.contains("NPS 80CCD(1B): ${formatInr(50_000.0)}"))
        assertTrue(summary.contains("Home loan interest: ${formatInr(200_000.0)}"))
        assertTrue(summary.contains("HRA exemption: ${formatInr(60_000.0)}"))
        assertTrue(summary.contains("Other deductions: ${formatInr(10_000.0)}"))

        // Results for each offer.
        assertTrue(summary.contains("Monthly in-hand: ${formatInr(resultA.monthlyInHand)}"))
        assertTrue(summary.contains("Annual in-hand: ${formatInr(resultA.annualInHand)}"))
        assertTrue(summary.contains("Income tax (annual): ${formatInr(resultA.incomeTax)}"))
        assertTrue(summary.contains("Monthly in-hand: ${formatInr(resultB.monthlyInHand)}"))
        assertTrue(summary.contains("Annual in-hand: ${formatInr(resultB.annualInHand)}"))
        assertTrue(summary.contains("Income tax (annual): ${formatInr(resultB.incomeTax)}"))

        // Verdict, B - A differences and disclaimer.
        assertTrue(
            summary.contains(
                "Offer B leaves ${formatInr(comparison.annualInHandDifference)} more per year " +
                    "(${formatInr(comparison.monthlyInHandDifference)}/month) in hand than Offer A.",
            ),
        )
        assertTrue(
            summary.contains(
                "Monthly in-hand difference (B - A): + " +
                    formatInr(comparison.monthlyInHandDifference),
            ),
        )
        assertTrue(
            summary.contains(
                "Annual in-hand difference (B - A): + " +
                    formatInr(comparison.annualInHandDifference),
            ),
        )
        assertTrue(
            summary.contains(
                "Annual tax difference (B - A): + ${formatInr(comparison.annualTaxDifference)}",
            ),
        )
        assertTrue(summary.contains("not tax advice"))
    }

    @Test
    fun compareSummary_reportsWhenOfferAIsBetter() {
        val offerA = OfferProfile(annualCtc = 2_000_000.0, regime = Regime.NEW, metro = true)
        val offerB = OfferProfile(annualCtc = 1_200_000.0, regime = Regime.NEW, metro = true)
        val comparison = OfferComparer.compare(offerA, offerB, SalaryAssumptions())
        val summary = buildCompareSummary(context, comparison)

        val diffAnnual = comparison.annualInHandDifference
        val diffMonthly = comparison.monthlyInHandDifference
        assertTrue(diffAnnual < 0.0)
        assertTrue(
            summary.contains(
                "Offer A leaves ${formatInr(-diffAnnual)} more per year " +
                    "(${formatInr(-diffMonthly)}/month) in hand than Offer B.",
            ),
        )
        assertTrue(
            summary.contains("Annual in-hand difference (B - A): - ${formatInr(-diffAnnual)}"),
        )
        assertTrue(
            summary.contains("Monthly in-hand difference (B - A): - ${formatInr(-diffMonthly)}"),
        )
    }

    @Test
    fun compareSummary_omitsUnsetAndInapplicableOldRegimeDeductions() {
        val offerA =
            OfferProfile(
                annualCtc = 1_500_000.0,
                regime = Regime.NEW,
                metro = true,
                deductions = TaxDeductions(section80C = 100_000.0, section80D = 25_000.0),
            )
        val offerB =
            OfferProfile(
                annualCtc = 1_500_000.0,
                regime = Regime.NEW,
                metro = true,
            )
        val summary = buildCompareSummary(context, OfferComparer.compare(offerA, offerB, SalaryAssumptions()))

        assertTrue(summary.contains("Both offers give the same estimated take-home."))
        assertFalse(summary.contains("Employer NPS"))
        assertFalse(summary.contains("Section 80C"))
        assertFalse(summary.contains("Section 80D"))
        assertFalse(summary.contains("NPS 80CCD(1B)"))
        assertFalse(summary.contains("Home loan interest"))
        assertFalse(summary.contains("HRA exemption"))
        assertFalse(summary.contains("Other deductions"))
        assertTrue(
            summary.contains("Annual in-hand difference (B - A): ${formatInr(0.0)}"),
        )
        assertTrue(summary.contains("not tax advice"))
    }
}
