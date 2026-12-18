package com.privacy.salarycalc

import com.privacy.salarycalc.logic.OfferComparer
import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.model.OfferProfile
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.TaxDeductions
import org.junit.Assert.assertEquals
import org.junit.Test

class OfferComparerTest {

    private val eps = 0.01

    @Test
    fun compare_evaluatesEachOfferAndReportsBDifferences() {
        val a = OfferProfile(
            annualCtc = 1_200_000.0,
            basicPercentOfCtc = 0.5,
            regime = Regime.NEW,
            metro = true
        )
        val b = OfferProfile(
            annualCtc = 1_800_000.0,
            basicPercentOfCtc = 0.4,
            regime = Regime.OLD,
            metro = false,
            deductions = TaxDeductions(section80C = 100_000.0, section80D = 25_000.0)
        )
        val comparison = OfferComparer.compare(a, b)
        val expectedA = SalaryCalculator.calculate(a.toSalaryInputs())
        val expectedB = SalaryCalculator.calculate(b.toSalaryInputs())

        assertEquals(expectedA.annualInHand, comparison.offerA.result.annualInHand, eps)
        assertEquals(expectedB.annualInHand, comparison.offerB.result.annualInHand, eps)
        assertEquals(expectedB.incomeTax, comparison.offerB.result.incomeTax, eps)
        assertEquals(expectedB.annualInHand - expectedA.annualInHand, comparison.annualInHandDifference, eps)
        assertEquals(expectedB.monthlyInHand - expectedA.monthlyInHand, comparison.monthlyInHandDifference, eps)
        assertEquals(expectedB.incomeTax - expectedA.incomeTax, comparison.annualTaxDifference, eps)
    }

    @Test
    fun identicalOffers_haveZeroDifference() {
        val a = OfferProfile(
            annualCtc = 1_500_000.0,
            regime = Regime.OLD,
            basicPercentOfCtc = 0.45,
            metro = false
        )
        val comparison = OfferComparer.compare(a, a)
        assertEquals(0.0, comparison.annualInHandDifference, eps)
        assertEquals(0.0, comparison.monthlyInHandDifference, eps)
        assertEquals(0.0, comparison.annualTaxDifference, eps)
    }
}
