package com.privacy.salarycalc

import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.logic.TaxCalculator
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.SalaryInputs
import com.privacy.salarycalc.ui.buildSalarySummary
import com.privacy.salarycalc.ui.buildTaxSummary
import com.privacy.salarycalc.ui.formatInr
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryTest {

    @Test
    fun salarySummary_includesKeyFiguresAndDisclaimer() {
        val inputs = SalaryInputs(annualCtc = 2_000_000.0, regime = Regime.NEW)
        val result = SalaryCalculator.calculate(inputs)
        val summary = buildSalarySummary(inputs, result)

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
        val summary = buildTaxSummary(result)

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
        val withSurcharge = buildTaxSummary(surchargeResult)
        assertTrue(withSurcharge.contains("Surcharge: ${formatInr(surchargeResult.surcharge)}"))
    }
}
