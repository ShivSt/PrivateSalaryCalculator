// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.Regime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Surcharge marginal-relief boundaries in both regimes. For the new regime the standard
 * deduction is ₹75,000; for the old regime (below 60) it is ₹50,000, so the gross incomes
 * below are chosen to land on exact taxable incomes around each threshold.
 */
class SurchargeBoundaryTest {
    private val eps = 0.01

    private fun newTax(gross: Double) = TaxCalculator.calculate(gross, Regime.NEW)

    private fun oldTax(gross: Double) = TaxCalculator.calculate(gross, Regime.OLD)

    @Test
    fun around50L_bothRegimes() {
        // New regime: taxable 49.9L / 50L / 50,00,010.
        val newBelow = newTax(5_065_000.0)
        assertEquals(4_990_000.0, newBelow.taxableIncome, eps)
        assertEquals(0.0, newBelow.surcharge, eps)

        val newAt = newTax(5_075_000.0)
        assertEquals(5_000_000.0, newAt.taxableIncome, eps)
        assertEquals(0.0, newAt.surcharge, eps)
        assertEquals(1_123_200.0, newAt.totalTax, eps)

        val newAbove = newTax(5_075_010.0)
        assertEquals(5_000_010.0, newAbove.taxableIncome, eps)
        assertEquals(1_080_003.0, newAbove.taxAfterRebate, eps)
        assertEquals(7.0, newAbove.surcharge, eps)
        assertEquals(1_123_210.0, newAbove.totalTax, eps)

        // Old regime: taxable 49.9L / 50L / 50,00,010.
        val oldBelow = oldTax(5_040_000.0)
        assertEquals(4_990_000.0, oldBelow.taxableIncome, eps)
        assertEquals(0.0, oldBelow.surcharge, eps)

        val oldAt = oldTax(5_050_000.0)
        assertEquals(5_000_000.0, oldAt.taxableIncome, eps)
        assertEquals(0.0, oldAt.surcharge, eps)
        assertEquals(1_365_000.0, oldAt.totalTax, eps)

        val oldAbove = oldTax(5_050_010.0)
        assertEquals(5_000_010.0, oldAbove.taxableIncome, eps)
        assertEquals(1_312_503.0, oldAbove.taxAfterRebate, eps)
        assertEquals(7.0, oldAbove.surcharge, eps)
        assertEquals(1_365_010.0, oldAbove.totalTax, eps)
    }

    @Test
    fun around1Cr_bothRegimes() {
        // New regime: taxable 99.9L / 1Cr / 1,00,00,010.
        val newBelow = newTax(10_065_000.0)
        assertEquals(9_990_000.0, newBelow.taxableIncome, eps)
        assertEquals(2_577_000.0, newBelow.taxAfterRebate, eps)
        assertEquals(257_700.0, newBelow.surcharge, eps)
        assertEquals(2_948_088.0, newBelow.totalTax, eps)

        val newAt = newTax(10_075_000.0)
        assertEquals(10_000_000.0, newAt.taxableIncome, eps)
        assertEquals(2_580_000.0, newAt.taxAfterRebate, eps)
        assertEquals(258_000.0, newAt.surcharge, eps)
        assertEquals(2_951_520.0, newAt.totalTax, eps)

        val newAbove = newTax(10_075_010.0)
        assertEquals(10_000_010.0, newAbove.taxableIncome, eps)
        assertEquals(2_580_003.0, newAbove.taxAfterRebate, eps)
        assertEquals(258_007.0, newAbove.surcharge, eps)
        assertEquals(2_951_530.0, newAbove.totalTax, eps)

        // Old regime: taxable 99.9L / 1Cr / 1,00,00,010.
        val oldBelow = oldTax(10_040_000.0)
        assertEquals(9_990_000.0, oldBelow.taxableIncome, eps)
        assertEquals(2_809_500.0, oldBelow.taxAfterRebate, eps)
        assertEquals(280_950.0, oldBelow.surcharge, eps)
        assertEquals(3_214_068.0, oldBelow.totalTax, eps)

        val oldAt = oldTax(10_050_000.0)
        assertEquals(10_000_000.0, oldAt.taxableIncome, eps)
        assertEquals(2_812_500.0, oldAt.taxAfterRebate, eps)
        assertEquals(281_250.0, oldAt.surcharge, eps)
        assertEquals(3_217_500.0, oldAt.totalTax, eps)

        val oldAbove = oldTax(10_050_010.0)
        assertEquals(10_000_010.0, oldAbove.taxableIncome, eps)
        assertEquals(2_812_503.0, oldAbove.taxAfterRebate, eps)
        assertEquals(281_257.0, oldAbove.surcharge, eps)
        assertEquals(3_217_510.0, oldAbove.totalTax, eps)
    }

    @Test
    fun around2Cr_bothRegimes() {
        // New regime: taxable 1,99,90,000 / 2Cr / 2,00,00,010.
        val newBelow = newTax(20_065_000.0)
        assertEquals(19_990_000.0, newBelow.taxableIncome, eps)
        assertEquals(5_577_000.0, newBelow.taxAfterRebate, eps)
        assertEquals(836_550.0, newBelow.surcharge, eps)
        assertEquals(6_670_092.0, newBelow.totalTax, eps)

        val newAt = newTax(20_075_000.0)
        assertEquals(20_000_000.0, newAt.taxableIncome, eps)
        assertEquals(5_580_000.0, newAt.taxAfterRebate, eps)
        assertEquals(837_000.0, newAt.surcharge, eps)
        assertEquals(6_673_680.0, newAt.totalTax, eps)

        val newAbove = newTax(20_075_010.0)
        assertEquals(20_000_010.0, newAbove.taxableIncome, eps)
        assertEquals(5_580_003.0, newAbove.taxAfterRebate, eps)
        assertEquals(837_007.0, newAbove.surcharge, eps)
        assertEquals(6_673_690.0, newAbove.totalTax, eps)

        // Old regime: taxable 1,99,90,000 / 2Cr / 2,00,00,010.
        val oldBelow = oldTax(20_040_000.0)
        assertEquals(19_990_000.0, oldBelow.taxableIncome, eps)
        assertEquals(5_809_500.0, oldBelow.taxAfterRebate, eps)
        assertEquals(871_425.0, oldBelow.surcharge, eps)
        assertEquals(6_948_162.0, oldBelow.totalTax, eps)

        val oldAt = oldTax(20_050_000.0)
        assertEquals(20_000_000.0, oldAt.taxableIncome, eps)
        assertEquals(5_812_500.0, oldAt.taxAfterRebate, eps)
        assertEquals(871_875.0, oldAt.surcharge, eps)
        assertEquals(6_951_750.0, oldAt.totalTax, eps)

        val oldAbove = oldTax(20_050_010.0)
        assertEquals(20_000_010.0, oldAbove.taxableIncome, eps)
        assertEquals(5_812_503.0, oldAbove.taxAfterRebate, eps)
        assertEquals(871_882.0, oldAbove.surcharge, eps)
        assertEquals(6_951_760.0, oldAbove.totalTax, eps)
    }

    @Test
    fun around5Cr_newRegimeStaysCappedAt25Percent() {
        val below = newTax(50_065_000.0) // taxable 4,99,90,000
        assertEquals(49_990_000.0, below.taxableIncome, eps)
        assertEquals(14_577_000.0, below.taxAfterRebate, eps)
        assertEquals(3_644_250.0, below.surcharge, eps)
        assertEquals(18_950_100.0, below.totalTax, eps)

        val at = newTax(50_075_000.0) // taxable 5Cr
        assertEquals(50_000_000.0, at.taxableIncome, eps)
        assertEquals(14_580_000.0, at.taxAfterRebate, eps)
        assertEquals(3_645_000.0, at.surcharge, eps)
        assertEquals(18_954_000.0, at.totalTax, eps)

        // Just above ₹5Cr the 37% band is capped to 25%, so there is no step-up or relief.
        val above = newTax(50_075_010.0) // taxable 5,00,00,010
        assertEquals(50_000_010.0, above.taxableIncome, eps)
        assertEquals(14_580_003.0, above.taxAfterRebate, eps)
        assertEquals(3_645_000.75, above.surcharge, eps)
        assertEquals(18_954_004.0, above.totalTax, eps)
        assertEquals(above.taxAfterRebate * 0.25, above.surcharge, eps)
        assertTrue(above.surcharge < above.taxAfterRebate * 0.37)
    }

    @Test
    fun around5Cr_oldRegimeGetsReliefJustAbove_andFull37PercentFurtherAbove() {
        val below = oldTax(50_040_000.0) // taxable 4,99,90,000
        assertEquals(49_990_000.0, below.taxableIncome, eps)
        assertEquals(14_809_500.0, below.taxAfterRebate, eps)
        assertEquals(3_702_375.0, below.surcharge, eps)
        assertEquals(19_252_350.0, below.totalTax, eps)

        val at = oldTax(50_050_000.0) // taxable 5Cr, 25% band
        assertEquals(50_000_000.0, at.taxableIncome, eps)
        assertEquals(14_812_500.0, at.taxAfterRebate, eps)
        assertEquals(3_703_125.0, at.surcharge, eps)
        assertEquals(19_256_250.0, at.totalTax, eps)

        // Just above ₹5Cr: full 37% would be ~₹54.8L, but marginal relief caps surcharge at
        // tax@5Cr × 25% + excess income - tax = 3,703,132.
        val above = oldTax(50_050_010.0) // taxable 5,00,00,010
        assertEquals(50_000_010.0, above.taxableIncome, eps)
        assertEquals(14_812_503.0, above.taxAfterRebate, eps)
        assertEquals(3_703_132.0, above.surcharge, eps)
        assertEquals(19_256_260.0, above.totalTax, eps)
        assertTrue(above.surcharge < above.taxAfterRebate * 0.37)

        // Far enough above ₹5Cr, marginal relief no longer binds and the full 37% band applies.
        val farAbove = oldTax(53_070_000.0) // taxable 5,30,20,000
        assertEquals(53_020_000.0, farAbove.taxableIncome, eps)
        assertEquals(15_718_500.0, farAbove.taxAfterRebate, eps)
        assertEquals(5_815_845.0, farAbove.surcharge, eps)
        assertEquals(farAbove.taxAfterRebate * 0.37, farAbove.surcharge, eps)
        assertEquals(22_395_719.0, farAbove.totalTax, eps)
    }
}
