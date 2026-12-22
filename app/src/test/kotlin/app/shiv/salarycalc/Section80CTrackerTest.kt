// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.Section80CTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Section80CTrackerTest {
    private val eps = 0.01

    @Test
    fun total_addsAllItemsAndEmployeePf() {
        val s =
            Section80CTracker.summarize(
                employeePf = 60_000.0,
                includeEmployeePf = true,
                ppf = 50_000.0,
                elss = 20_000.0,
                lifeInsurance = 15_000.0,
                tuitionFees = 10_000.0,
                homeLoanPrincipal = 25_000.0,
                other = 5_000.0,
                cap = 150_000.0,
            )
        assertEquals(125_000.0, s.nonEmployeePfTotal, eps)
        assertEquals(60_000.0, s.employeePf, eps)
        assertEquals(185_000.0, s.total, eps)
        assertEquals(150_000.0, s.eligible, eps)
        assertEquals(35_000.0, s.overCap, eps)
        assertEquals(0.0, s.remaining, eps)
        assertFalse(s.withinCap)
    }

    @Test
    fun excludedEmployeePf_isNotCounted() {
        val s =
            Section80CTracker.summarize(
                employeePf = 60_000.0,
                includeEmployeePf = false,
                ppf = 50_000.0,
                cap = 150_000.0,
            )
        assertEquals(0.0, s.employeePf, eps)
        assertEquals(50_000.0, s.total, eps)
        assertEquals(50_000.0, s.nonEmployeePfTotal, eps)
        assertEquals(100_000.0, s.remaining, eps)
        assertTrue(s.withinCap)
    }

    @Test
    fun negativeEntries_areIgnoredAndExactlyAtCapIsWithin() {
        val s =
            Section80CTracker.summarize(
                ppf = -5_000.0,
                elss = 150_000.0,
                other = -1.0,
                cap = 150_000.0,
            )
        assertEquals(150_000.0, s.total, eps)
        assertEquals(150_000.0, s.eligible, eps)
        assertEquals(0.0, s.remaining, eps)
        assertEquals(0.0, s.overCap, eps)
        assertTrue(s.withinCap)
    }
}
