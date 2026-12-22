// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.HraCalculator
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.TaxData
import org.junit.Assert.assertEquals
import org.junit.Test

class HraCalculatorTest {
    private val eps = 0.01
    private val fy = FinancialYear.FY_2026_27

    @Test
    fun metroExemption_isLowestOfTheThreeLimits() {
        // Basic 10L, HRA received 5L, rent 4L -> rent - 10% of basic = 3L is lowest.
        assertEquals(
            300_000.0,
            HraCalculator.exemption(400_000.0, 1_000_000.0, 500_000.0, true, fy),
            eps,
        )
        // Rent 6L -> HRA received and 50% of basic are both 5L; the lowest is 5L.
        assertEquals(
            500_000.0,
            HraCalculator.exemption(600_000.0, 1_000_000.0, 500_000.0, true, fy),
            eps,
        )
        // Actual HRA received of 1L is the lowest.
        assertEquals(
            100_000.0,
            HraCalculator.exemption(600_000.0, 1_000_000.0, 100_000.0, true, fy),
            eps,
        )
    }

    @Test
    fun nonMetro_uses40PercentOfBasic() {
        // Basic 10L, HRA received 5L, rent 6L -> 40% of basic = 4L is lowest.
        assertEquals(
            400_000.0,
            HraCalculator.exemption(600_000.0, 1_000_000.0, 500_000.0, false, fy),
            eps,
        )
        val b = HraCalculator.breakdown(600_000.0, 1_000_000.0, 500_000.0, false, fy)
        assertEquals(400_000.0, b.percentOfBasic, eps)
        assertEquals(500_000.0, b.actualHraReceived, eps)
        assertEquals(500_000.0, b.rentMinusTenPercentOfBasic, eps)
        assertEquals(400_000.0, b.exemption, eps)
    }

    @Test
    fun rentAtOrBelowTenPercentOfBasic_givesZeroExemption() {
        // Rent - 10% of basic is negative -> clamped to 0, so the exemption is 0.
        assertEquals(
            0.0,
            HraCalculator.exemption(50_000.0, 1_000_000.0, 500_000.0, true, fy),
            eps,
        )
        assertEquals(
            0.0,
            HraCalculator.exemption(100_000.0, 1_000_000.0, 500_000.0, true, fy),
            eps,
        )
        val b = HraCalculator.breakdown(50_000.0, 1_000_000.0, 500_000.0, true, fy)
        assertEquals(0.0, b.rentMinusTenPercentOfBasic, eps)
        assertEquals(0.0, b.exemption, eps)
    }

    @Test
    fun zeroOrNegativeInputs_areClampedToZero() {
        assertEquals(0.0, HraCalculator.exemption(0.0, 1_000_000.0, 500_000.0, true, fy), eps)
        assertEquals(0.0, HraCalculator.exemption(500_000.0, 0.0, 500_000.0, true, fy), eps)
        assertEquals(0.0, HraCalculator.exemption(-100.0, -100.0, -50.0, true, fy), eps)
        assertEquals(0.0, HraCalculator.exemption(500_000.0, 1_000_000.0, 0.0, true, fy), eps)
    }

    @Test
    fun percentages_comeFromTheFinancialYearConfig() {
        for (year in FinancialYear.entries) {
            val salary = TaxData.config(year).salary
            val metro = HraCalculator.breakdown(1_000_000.0, 1_000_000.0, 0.0, true, year)
            assertEquals(1_000_000.0 * salary.hraMetroPercent, metro.percentOfBasic, eps)
            val nonMetro = HraCalculator.breakdown(1_000_000.0, 1_000_000.0, 0.0, false, year)
            assertEquals(1_000_000.0 * salary.hraNonMetroPercent, nonMetro.percentOfBasic, eps)
        }
    }
}
