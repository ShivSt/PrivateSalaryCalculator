package com.privacy.salarycalc

import com.privacy.salarycalc.logic.HraCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class HraCalculatorTest {

    private val eps = 0.01

    @Test
    fun metroExemption_isLowestOfTheThreeLimits() {
        // Basic 10L, HRA received 5L, rent 4L -> rent - 10% of basic = 3L is lowest.
        assertEquals(300_000.0, HraCalculator.exemption(400_000.0, 1_000_000.0, 500_000.0, true), eps)
        // Rent 6L -> HRA received and 50% of basic are both 5L; the lowest is 5L.
        assertEquals(500_000.0, HraCalculator.exemption(600_000.0, 1_000_000.0, 500_000.0, true), eps)
        // Actual HRA received of 1L is the lowest.
        assertEquals(100_000.0, HraCalculator.exemption(600_000.0, 1_000_000.0, 100_000.0, true), eps)
    }

    @Test
    fun nonMetro_uses40PercentOfBasic() {
        // Basic 10L, HRA received 5L, rent 6L -> 40% of basic = 4L is lowest.
        assertEquals(400_000.0, HraCalculator.exemption(600_000.0, 1_000_000.0, 500_000.0, false), eps)
        val b = HraCalculator.breakdown(600_000.0, 1_000_000.0, 500_000.0, false)
        assertEquals(400_000.0, b.percentOfBasic, eps)
        assertEquals(500_000.0, b.actualHraReceived, eps)
        assertEquals(500_000.0, b.rentMinusTenPercentOfBasic, eps)
        assertEquals(400_000.0, b.exemption, eps)
    }

    @Test
    fun rentAtOrBelowTenPercentOfBasic_givesZeroExemption() {
        // Rent - 10% of basic is negative -> clamped to 0, so the exemption is 0.
        assertEquals(0.0, HraCalculator.exemption(50_000.0, 1_000_000.0, 500_000.0, true), eps)
        assertEquals(0.0, HraCalculator.exemption(100_000.0, 1_000_000.0, 500_000.0, true), eps)
        val b = HraCalculator.breakdown(50_000.0, 1_000_000.0, 500_000.0, true)
        assertEquals(0.0, b.rentMinusTenPercentOfBasic, eps)
        assertEquals(0.0, b.exemption, eps)
    }

    @Test
    fun zeroOrNegativeInputs_areClampedToZero() {
        assertEquals(0.0, HraCalculator.exemption(0.0, 1_000_000.0, 500_000.0, true), eps)
        assertEquals(0.0, HraCalculator.exemption(500_000.0, 0.0, 500_000.0, true), eps)
        assertEquals(0.0, HraCalculator.exemption(-100.0, -100.0, -50.0, true), eps)
        assertEquals(0.0, HraCalculator.exemption(500_000.0, 1_000_000.0, 0.0, true), eps)
    }
}
