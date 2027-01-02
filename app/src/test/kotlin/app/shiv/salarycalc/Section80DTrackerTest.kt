// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.runtime.saveable.SaverScope
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.Section80DTracker
import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Caps, preventive check-up sub-limit, computeOld parity and saver for split 80D (#228). */
class Section80DTrackerTest {
    @Test
    fun allFyAgeAndSeniorCombinationsCapBucketsIndependently() {
        for (fy in FinancialYear.entries) {
            for (age in AgeBand.entries) {
                for (parentsSenior in listOf(false, true)) {
                    val expectedSelf = InputLimits.section80DCap(age, fy)
                    val expectedParents = InputLimits.section80DParentsCap(parentsSenior, fy)
                    val s =
                        Section80DTracker.summarize(
                            self = 100_000.0,
                            parents = 100_000.0,
                            parentsSenior = parentsSenior,
                            preventiveCheckup = 20_000.0,
                            ageBand = age,
                            financialYear = fy,
                        )
                    assertEquals("self cap $fy/$age/$parentsSenior", expectedSelf, s.selfCap, 0.01)
                    assertEquals("parents cap $fy/$age/$parentsSenior", expectedParents, s.parentsCap, 0.01)
                    assertEquals(expectedSelf, s.selfApplied, 0.01)
                    assertEquals(expectedParents, s.parentsApplied, 0.01)
                    assertEquals(0.0, s.preventiveApplied, 0.01)
                    assertEquals(expectedSelf + expectedParents, s.total, 0.01)
                }
            }
        }
    }

    @Test
    fun preventiveCheckupStaysWithinFiveThousandAndFitsAvailableRoom() {
        val s =
            Section80DTracker.summarize(
                self = 20_000.0,
                parents = 20_000.0,
                parentsSenior = false,
                preventiveCheckup = 9_000.0,
                ageBand = AgeBand.BELOW_60,
                financialYear = FinancialYear.FY_2026_27,
            )
        assertEquals(5_000.0, s.preventiveApplied, 0.01)
        assertEquals(25_000.0, s.selfApplied, 0.01)
        assertEquals(20_000.0, s.parentsApplied, 0.01)
        assertEquals(45_000.0, s.total, 0.01)

        // No room left once both buckets are at their caps: preventive contributes nothing.
        val full =
            Section80DTracker.summarize(
                self = 25_000.0,
                parents = 25_000.0,
                parentsSenior = false,
                preventiveCheckup = 5_000.0,
                ageBand = AgeBand.BELOW_60,
                financialYear = FinancialYear.FY_2026_27,
            )
        assertEquals(0.0, full.preventiveApplied, 0.01)
        assertEquals(50_000.0, full.total, 0.01)
    }

    @Test
    fun splitBucketsFeedComputeOldAndCanExceedSingleAgeCap() {
        val gross = 1_500_000.0
        val legacy =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.OLD,
                financialYear = FinancialYear.FY_2026_27,
                ageBand = AgeBand.BELOW_60,
                deductions = TaxDeductions(section80D = 50_000.0),
            )
        val split =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.OLD,
                financialYear = FinancialYear.FY_2026_27,
                ageBand = AgeBand.BELOW_60,
                deductions =
                    TaxDeductions(
                        section80DSelf = 25_000.0,
                        section80DParents = 50_000.0,
                        parentsSenior = true,
                        preventiveCheckup = 5_000.0,
                    ),
            )
        // Legacy single 80D is capped at ₹25k by taxpayer age; split allows ₹25k + ₹50k.
        assertEquals(75_000.0, legacy.totalDeductions, 0.01)
        assertEquals(125_000.0, split.totalDeductions, 0.01)
        assertTrue(split.taxableIncome < legacy.taxableIncome)
        assertTrue(split.totalTax < legacy.totalTax)

        // Same eligible total gives identical tax when expressed via the legacy bucket.
        val equivalent =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.OLD,
                financialYear = FinancialYear.FY_2026_27,
                ageBand = AgeBand.BELOW_60,
                deductions = TaxDeductions(section80D = 25_000.0),
            )
        val equivalentSplit =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.OLD,
                financialYear = FinancialYear.FY_2026_27,
                ageBand = AgeBand.BELOW_60,
                deductions =
                    TaxDeductions(
                        section80DSelf = 25_000.0,
                        parentsSenior = false,
                    ),
            )
        assertEquals(equivalent.totalTax, equivalentSplit.totalTax, 0.01)
    }

    @Test
    fun projectionsAndKeyedSaverPreserveSplit80D() {
        val state =
            CalculatorState(
                ageBand = AgeBand.BELOW_60,
                d80dSelf = "20000",
                d80dParents = "50000",
                parentsSenior = true,
                d80dPreventive = "4000",
                income = "1200000",
                regime = Regime.OLD,
            )
        val summary = CalculatorProjections.section80DSummary(state)
        assertEquals(24_000.0, summary.selfApplied, 0.01)
        assertEquals(50_000.0, summary.parentsApplied, 0.01)
        assertEquals(4_000.0, summary.preventiveApplied, 0.01)
        assertEquals(74_000.0, summary.total, 0.01)
        assertTrue(CalculatorProjections.usesSplit80D(state))
        assertEquals(24_000.0, CalculatorProjections.taxDeductions(state).section80DSelf, 0.01)
        assertEquals(50_000.0, CalculatorProjections.taxDeductions(state).section80DParents, 0.01)
        assertEquals(74_000.0, CalculatorProjections.taxDeductions(state).section80D, 0.01)
        assertEquals(74_000.0, CalculatorProjections.salaryInputs(state).deductions.section80D, 0.01)

        val saver = CalculatorState.saver()
        val saved = with(saver) { SaverScope { true }.save(state) }
        val restored = saver.restore(saved!!)!!
        assertEquals("20000", restored.d80dSelf)
        assertEquals("50000", restored.d80dParents)
        assertTrue(restored.parentsSenior)
        assertEquals("4000", restored.d80dPreventive)

        // Editing the legacy field supersedes the split helper.
        restored.d80d = "10000"
        assertEquals("", restored.d80dSelf)
        assertEquals("", restored.d80dParents)
        assertEquals("", restored.d80dPreventive)
        assertTrue(!restored.parentsSenior)
    }
}
