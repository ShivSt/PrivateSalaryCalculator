// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxBracket
import app.shiv.salarycalc.model.TaxData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaxConfigInvariantTest {
    private val eps = 1e-9

    @Test
    fun everyFinancialYearHasConfig_andLatestHasConfig() {
        for (fy in FinancialYear.entries) {
            val cfg = TaxData.configs[fy]
            assertNotNull("Missing tax config for $fy", cfg)
            assertEquals(fy, cfg!!.year)
        }
        assertTrue(
            "FinancialYear.latest must have a config",
            TaxData.configs.containsKey(FinancialYear.latest),
        )
        assertEquals(FinancialYear.latest, TaxData.config(FinancialYear.latest).year)
    }

    @Test
    fun newRegimeSlabs_haveAscendingBounds_firstStartsAtZero_andValidRates() {
        for ((fy, cfg) in TaxData.configs) {
            assertValidSlabs("$fy new regime", cfg.newRegime.slabs)
            assertEquals(
                "$fy new regime first slab should start at 0 with a 0% rate",
                0.0,
                cfg.newRegime.slabs
                    .first()
                    .rate,
                eps,
            )
        }
    }

    @Test
    fun oldRegimeSlabs_haveAscendingBounds_firstStartsAtZero_andValidRates() {
        for ((fy, cfg) in TaxData.configs) {
            assertValidSlabs("$fy old regime upper brackets", cfg.oldRegime.upperBrackets)
            for (age in AgeBand.entries) {
                val exemption = cfg.oldRegime.exemptionFor(age)
                assertTrue("$fy $age exemption must be positive", exemption > 0.0)
                val slabs =
                    buildList {
                        // The first bracket covers 0..exemption at 0%.
                        add(TaxBracket(exemption, 0.0))
                        cfg.oldRegime.upperBrackets.forEach { bracket ->
                            if (bracket.upTo == null || bracket.upTo > exemption) add(bracket)
                        }
                    }
                assertValidSlabs("$fy old regime $age", slabs)
                assertEquals(0.0, slabs.first().rate, eps)
            }
        }
    }

    @Test
    fun surchargeBands_areAscendingWithValidRates() {
        for ((fy, cfg) in TaxData.configs) {
            val bands = cfg.surchargeBands
            assertTrue("$fy must define surcharge bands", bands.isNotEmpty())
            assertTrue("$fy first surcharge threshold must be positive", bands.first().incomeAbove > 0.0)
            var previousIncome: Double? = null
            var previousRate: Double? = null
            for ((index, band) in bands.withIndex()) {
                val prevIncome = previousIncome
                if (prevIncome != null) {
                    assertTrue(
                        "$fy surcharge thresholds must strictly ascend at $index",
                        band.incomeAbove > prevIncome,
                    )
                }
                val prevRate = previousRate
                if (prevRate != null) {
                    assertTrue(
                        "$fy surcharge rates must ascend at $index",
                        band.rate > prevRate,
                    )
                }
                assertTrue("$fy surcharge rate ${band.rate} out of range", band.rate in 0.0..1.0)
                previousIncome = band.incomeAbove
                previousRate = band.rate
            }
            assertTrue("$fy cess rate out of range", cfg.cessRate in 0.0..1.0)
            assertTrue(
                "$fy new-regime surcharge cap out of range",
                cfg.newRegimeSurchargeCap in 0.0..1.0,
            )
            assertTrue(
                "$fy new-regime surcharge cap must not exceed the highest band",
                cfg.newRegimeSurchargeCap <= bands.maxOf { it.rate },
            )
        }
    }

    @Test
    fun zeroIncomeProducesNoSlabTaxInEitherRegime() {
        for ((fy, cfg) in TaxData.configs) {
            for (regime in Regime.entries) {
                val r = TaxCalculator.calculate(0.0, regime, fy)
                assertEquals("$fy $regime taxable income", 0.0, r.taxableIncome, eps)
                assertEquals("$fy $regime tax before rebate", 0.0, r.taxBeforeRebate, eps)
                assertEquals("$fy $regime total tax", 0.0, r.totalTax, eps)
            }
        }
    }

    @Test
    fun salaryConfig_hasValidRatesAndCaps() {
        for ((fy, cfg) in TaxData.configs) {
            val s = cfg.salary
            assertTrue("$fy PF rate out of range", s.pfRate in 0.0..1.0)
            assertTrue("$fy PF wage ceiling must be positive", s.pfWageCeiling > 0.0)
            assertTrue("$fy gratuity rate out of range", s.gratuityRate in 0.0..1.0)
            assertTrue("$fy metro HRA percent out of range", s.hraMetroPercent in 0.0..1.0)
            assertTrue("$fy non-metro HRA percent out of range", s.hraNonMetroPercent in 0.0..1.0)
            assertTrue("$fy rent-basic percent out of range", s.hraRentBasicPercent in 0.0..1.0)
            assertTrue(
                "$fy metro HRA should not be lower than non-metro",
                s.hraMetroPercent >= s.hraNonMetroPercent,
            )
            assertTrue("$fy PT default must be non-negative", s.professionalTaxDefault >= 0.0)
            assertTrue("$fy PT max must be positive", s.professionalTaxMax > 0.0)
            assertTrue(
                "$fy PT default must not exceed the max",
                s.professionalTaxDefault <= s.professionalTaxMax,
            )
            assertEquals(
                "$fy PF at the ceiling",
                s.pfWageCeiling * s.pfRate * 12.0,
                s.pfAnnualAtCeiling,
                eps,
            )
        }
    }

    private fun assertValidSlabs(
        label: String,
        slabs: List<TaxBracket>,
    ) {
        assertTrue("$label must have at least one slab", slabs.isNotEmpty())
        val firstUpper = slabs.first().upTo
        assertNotNull("$label first slab must have an upper bound", firstUpper)
        assertTrue(
            "$label first slab must cover income starting at 0",
            firstUpper!! > 0.0,
        )
        var previousUpper: Double? = null
        for ((index, slab) in slabs.withIndex()) {
            assertTrue(
                "$label slab $index rate ${slab.rate} must be between 0 and 1",
                slab.rate in 0.0..1.0,
            )
            val upTo = slab.upTo
            if (index == slabs.lastIndex) {
                assertNull("$label final slab must be open-ended", upTo)
            } else {
                assertNotNull("$label slab $index must have an upper bound", upTo)
                val upper = upTo!!
                val prev = previousUpper
                if (prev != null) {
                    assertTrue(
                        "$label upper bounds must strictly ascend: $prev then $upper",
                        upper > prev,
                    )
                }
                previousUpper = upper
            }
        }
    }
}
