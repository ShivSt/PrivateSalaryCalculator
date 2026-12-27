// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.Paise
import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.model.TaxResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToLong

/**
 * Money invariants for the integer-paise tax engine (#209).
 *
 * The engine works in whole paise; the public [TaxResult] exposes rupees as [Double] for
 * the UI. These tests convert those values back to paise (exact for values built from
 * paise) so each reconciliation is checked at the engine's own precision.
 */
class TaxEngineInvariantTest {
    private fun paise(rupees: Double): Long = (rupees * 100.0).roundToLong()

    private fun assertWholeRupees(
        label: String,
        result: TaxResult,
    ) {
        val totalPaise = paise(result.totalTax)
        assertTrue("$label total tax must be non-negative", totalPaise >= 0L)
        assertEquals(
            "$label total tax must be a multiple of ₹10 (s.288B / s.516)",
            0L,
            totalPaise % (Paise.PER_RUPEE * 10L),
        )
        assertEquals("$label monthly tax", result.totalTax / 12.0, result.monthlyTax, 1e-9)
    }

    private fun assertBreakdownReconciles(
        label: String,
        result: TaxResult,
    ) {
        val cfg = TaxData.config(result.financialYear)
        val taxable = paise(result.taxableIncome)
        val before = paise(result.taxBeforeRebate)
        val rebate = paise(result.rebate87A)
        val after = paise(result.taxAfterRebate)
        val surcharge = paise(result.surcharge)
        val cess = paise(result.cess)
        val total = paise(result.totalTax)

        // sum(slabwise.tax) reconciles with taxBeforeRebate exactly, not just within display rounding.
        assertEquals("$label sum(slabwise.tax) vs taxBeforeRebate", before, result.slabwise.sumOf { paise(it.tax) })
        assertTrue("$label taxAfterRebate <= taxBeforeRebate", after <= before)
        assertTrue("$label taxAfterRebate >= 0", after >= 0L)
        assertTrue("$label rebate87A >= 0", rebate >= 0L)

        // Rebate and marginal relief reconcile with the statutory config.
        when (result.regime) {
            Regime.NEW -> {
                val rebateLimit = paise(cfg.newRegime.rebateTaxableLimit)
                val maxRebate = paise(cfg.newRegime.rebateMaxAmount)
                if (taxable <= rebateLimit) {
                    assertEquals("$label new-regime rebate87A", minOf(before, maxRebate), rebate)
                    assertEquals("$label new-regime taxAfterRebate", before - rebate, after)
                } else {
                    assertEquals("$label no rebate87A above the limit", 0L, rebate)
                    assertEquals("$label new-regime marginal relief", minOf(before, taxable - rebateLimit), after)
                }
            }

            Regime.OLD -> {
                val rebateLimit = paise(cfg.oldRegime.rebateTaxableLimit)
                val maxRebate = paise(cfg.oldRegime.rebateMaxAmount)
                assertEquals(
                    "$label old-regime rebate87A",
                    if (taxable <= rebateLimit) minOf(before, maxRebate) else 0L,
                    rebate,
                )
                assertEquals("$label old-regime taxAfterRebate", before - rebate, after)
            }
        }

        for (row in result.slabwise) {
            val inSlab = paise(row.taxableInSlab)
            val rateBps = Paise.rateToBasisPoints(row.ratePercent / 100.0)
            assertEquals("$label slab row tax vs rate", Paise.percentOf(inSlab, rateBps), paise(row.tax))
            assertTrue("$label slab row taxableInSlab > 0", inSlab > 0L)
            assertTrue("$label slab row tax > 0", paise(row.tax) > 0L)
        }
        if (result.slabwise.isNotEmpty()) {
            val last = result.slabwise.last()
            assertEquals(
                "$label slabwise rows must cover all taxable income",
                taxable,
                paise(last.from) + paise(last.taxableInSlab),
            )
        }

        val expectedCess = Paise.percentOf(after + surcharge, Paise.rateToBasisPoints(cfg.cessRate))
        assertEquals("$label cess vs configured cess rate on tax after rebate + surcharge", expectedCess, cess)
        assertEquals(
            "$label totalTax vs the engine rounding policy",
            Paise.roundFinalTax(after + surcharge + cess),
            total,
        )
        assertWholeRupees(label, result)
    }

    @Test
    fun slabwiseRowsReconcileWithTaxBeforeRebate_acrossTheConfigMatrix() {
        val incomes =
            listOf(
                0.0,
                249_999.0,
                250_000.0,
                250_010.0,
                400_000.0,
                499_990.0,
                500_000.0,
                500_010.0,
                800_000.0,
                999_990.0,
                1_000_000.0,
                1_199_990.0,
                1_200_000.0,
                1_200_010.0,
                1_300_000.0,
                1_600_000.0,
                2_000_000.0,
                2_400_000.0,
                2_400_010.0,
                4_990_000.0,
                5_000_000.0,
                5_000_010.0,
                5_075_000.0,
                5_085_000.0,
                6_000_000.0,
                9_990_000.0,
                10_000_000.0,
                10_000_010.0,
                20_000_000.0,
                20_000_010.0,
                49_990_000.0,
                50_000_000.0,
                50_000_010.0,
                53_070_000.0,
            )
        for (fy in FinancialYear.entries) {
            for (regime in Regime.entries) {
                for (ageBand in AgeBand.entries) {
                    for (income in incomes) {
                        val label = "$fy $regime $ageBand income=$income"
                        val result = TaxCalculator.calculate(income, regime, fy, ageBand)
                        assertBreakdownReconciles(label, result)
                    }
                }
            }
        }
    }

    @Test
    fun breakdownStaysReconciled_withDeductionsNpsAndPaiseInputs() {
        val deductions =
            TaxDeductions(
                nps80CCD2 = 150_000.0,
                section80C = 180_000.0,
                section80D = 60_000.0,
                nps80CCD1B = 70_000.0,
                homeLoanInterest = 250_000.0,
                hraExemption = 120_000.0,
                otherDeductions = 15_000.0,
            )
        val incomes =
            listOf(
                500_000.0,
                1_000_000.0,
                1_500_000.0,
                2_000_000.0,
                3_500_000.0,
                5_075_000.0,
                6_000_000.0,
                10_075_000.0,
                20_075_000.0,
                50_075_000.0,
                1_234_567.89,
            )
        for (fy in FinancialYear.entries) {
            for (regime in Regime.entries) {
                for (ageBand in AgeBand.entries) {
                    for (income in incomes) {
                        for (salaried in listOf(true, false)) {
                            val label = "$fy $regime $ageBand income=$income salaried=$salaried"
                            val result =
                                TaxCalculator.calculate(
                                    grossIncome = income,
                                    regime = regime,
                                    financialYear = fy,
                                    ageBand = ageBand,
                                    deductions = deductions,
                                    salaried = salaried,
                                    professionalTax = 2_400.0,
                                    basicSalary = 1_000_000.0,
                                )
                            assertBreakdownReconciles(label, result)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun boundaryConversionsAndPercentOfRoundHalfUp() {
        assertEquals(123_456L, Paise.fromRupees(1_234.56))
        assertEquals(123_457L, Paise.fromRupees(1_234.565))
        assertEquals(123_456L, Paise.fromRupees(1_234.564))
        assertEquals(0L, Paise.fromRupees(-1.0))
        assertEquals(0L, Paise.fromRupees(Double.NaN))
        assertEquals(0L, Paise.fromRupees(Double.POSITIVE_INFINITY))

        assertEquals(500L, Paise.rateToBasisPoints(0.05))
        assertEquals(1_400L, Paise.rateToBasisPoints(0.14))
        assertEquals(5.0, Paise.basisPointsToPercent(500L), 0.0)
        assertEquals(1_234.56, Paise.toRupees(123_456L), 0.0)

        assertEquals(15_000L, Paise.percentOf(1_000_000L, 150L)) // ₹10,000 at 1.5% -> ₹150
        assertEquals(1L, Paise.percentOf(1L, 5_000L)) // 0.5 paise rounds up
        assertEquals(0L, Paise.percentOf(1L, 4_999L)) // 0.4999 paise rounds down
    }

    @Test
    fun finalTaxRoundingIgnoresPaiseThenRoundsHalfUpToTheNearestTenRupees() {
        // s.288B (FY 2025-26) and s.516 (FY 2026-27 onwards): ignore paise, then round
        // the final amount payable to the nearest ₹10, 5 up (#205).
        assertEquals(6_234_000L, Paise.roundFinalTax(6_234_499L)) // ₹62,344.99 -> ₹62,340
        assertEquals(6_235_000L, Paise.roundFinalTax(6_234_500L)) // ₹62,345.00 -> ₹62,350
        assertEquals(6_235_000L, Paise.roundFinalTax(6_234_501L)) // ₹62,345.01 -> ₹62,350
        assertEquals(6_235_000L, Paise.roundFinalTax(6_234_990L)) // ₹62,349.90 -> ₹62,350
        assertEquals(0L, Paise.roundFinalTax(0L))
    }

    @Test
    fun statutoryNearestTenRoundingIgnoresPaiseBeforeRounding() {
        // s.288A (FY 2025-26) and s.516 (FY 2026-27 onwards), for total income as well as
        // tax under s.288B / s.516: ignore paise, then round to the nearest ₹10, 5 up.
        assertEquals(123_000L, Paise.roundToTenRupees(123_499L)) // ₹1,234.99 -> ₹1,230
        assertEquals(124_000L, Paise.roundToTenRupees(123_500L)) // ₹1,235.00 -> ₹1,240
        assertEquals(124_000L, Paise.roundToTenRupees(123_501L)) // ₹1,235.01 -> ₹1,240
        assertEquals(123_000L, Paise.roundToTenRupees(122_500L)) // ₹1,225.00 -> ₹1,230
        assertEquals(122_000L, Paise.roundToTenRupees(122_499L)) // ₹1,224.99 -> ₹1,220

        // The Income Tax Department's own illustration (s.288A / s.288B / s.516).
        assertEquals(25_284_000L, Paise.roundToTenRupees(25_284_499L)) // ₹2,52,844.99 -> ₹2,52,840
        assertEquals(25_285_000L, Paise.roundToTenRupees(25_284_500L)) // ₹2,52,845.00 -> ₹2,52,850
        assertEquals(25_285_000L, Paise.roundToTenRupees(25_284_601L)) // ₹2,52,846.01 -> ₹2,52,850
    }

    @Test
    fun taxableIncomeIgnoresPaiseThenRoundsHalfUpToTheNearestTenRupees() {
        fun roundToTen(rupees: Double): Double = Paise.toRupees(Paise.roundToTenRupees(Paise.fromRupees(rupees)))

        assertEquals(62_340.0, roundToTen(62_344.99), 0.0)
        assertEquals(62_340.0, roundToTen(62_344.50), 0.0)
        assertEquals(62_350.0, roundToTen(62_345.00), 0.0)
        assertEquals(62_350.0, roundToTen(62_345.01), 0.0)
        assertEquals(62_350.0, roundToTen(62_349.99), 0.0)

        // Through the calculator: ₹10,00,005 rounds up to ₹10,00,010, never down at a tie;
        // a paise fraction below the tie follows the statute's ignore-paise step.
        val tie = TaxCalculator.calculate(1_000_005.0, Regime.NEW, salaried = false)
        assertEquals(1_000_010.0, tie.taxableIncome, 0.0)
        val belowTie = TaxCalculator.calculate(1_000_004.99, Regime.NEW, salaried = false)
        assertEquals(1_000_000.0, belowTie.taxableIncome, 0.0)

        // The Income Tax Department's illustration under s.288A / s.516.
        assertEquals(252_840.0, TaxCalculator.calculate(252_844.99, Regime.NEW, salaried = false).taxableIncome, 0.0)
        assertEquals(252_850.0, TaxCalculator.calculate(252_845.0, Regime.NEW, salaried = false).taxableIncome, 0.0)
        assertEquals(252_850.0, TaxCalculator.calculate(252_846.01, Regime.NEW, salaried = false).taxableIncome, 0.0)
    }
}
