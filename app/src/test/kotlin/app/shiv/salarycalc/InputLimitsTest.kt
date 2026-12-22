// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class InputLimitsTest {
    private val eps = 0.01

    @Test
    fun employerNpsCap_usesConfigRates_14PercentNew_and10PercentOld() {
        for (fy in FinancialYear.entries) {
            val cfg = TaxData.config(fy)
            assertEquals(0.14, cfg.newRegime.npsEmployerCapRate, 1e-9)
            assertEquals(0.10, cfg.oldRegime.npsEmployerCapRate, 1e-9)

            assertEquals(
                140_000.0,
                InputLimits.employerNpsCap(1_000_000.0, Regime.NEW, fy),
                eps,
            )
            assertEquals(
                100_000.0,
                InputLimits.employerNpsCap(1_000_000.0, Regime.OLD, fy),
                eps,
            )
        }
        assertEquals(0.0, InputLimits.employerNpsCap(0.0, Regime.NEW, FinancialYear.latest), eps)
        assertEquals(
            0.0,
            InputLimits.employerNpsCap(-100_000.0, Regime.OLD, FinancialYear.latest),
            eps,
        )
    }

    @Test
    fun employerNpsRatePercent_matchesTaxDataForEveryRegimeAndFinancialYear() {
        for (fy in FinancialYear.entries) {
            for (regime in Regime.entries) {
                val rate =
                    when (regime) {
                        Regime.NEW -> TaxData.config(fy).newRegime.npsEmployerCapRate
                        Regime.OLD -> TaxData.config(fy).oldRegime.npsEmployerCapRate
                    }
                assertEquals(rate, InputLimits.employerNpsCapRate(regime, fy), 1e-9)
                assertEquals(
                    (rate * 100).roundToInt(),
                    InputLimits.employerNpsRatePercent(regime, fy),
                )
            }
        }
    }

    @Test
    fun statutoryCaps_matchTaxDataForEveryFinancialYear() {
        for (fy in FinancialYear.entries) {
            val or = TaxData.config(fy).oldRegime
            assertEquals(or.cap80C, InputLimits.section80CCap(fy), eps)
            assertEquals(or.cap80CCD1B, InputLimits.section80CCD1BCap(fy), eps)
            assertEquals(or.capHomeLoanInterest, InputLimits.homeLoanInterestCap(fy), eps)
            assertEquals(or.cap80D, InputLimits.section80DCap(AgeBand.BELOW_60, fy), eps)
            assertEquals(or.cap80DSenior, InputLimits.section80DCap(AgeBand.SENIOR_60_80, fy), eps)
            assertEquals(
                or.cap80DSenior,
                InputLimits.section80DCap(AgeBand.SUPER_SENIOR_80_PLUS, fy),
                eps,
            )
        }
        assertEquals(150_000.0, InputLimits.section80CCap(FinancialYear.latest), eps)
        assertEquals(50_000.0, InputLimits.section80CCD1BCap(FinancialYear.latest), eps)
        assertEquals(200_000.0, InputLimits.homeLoanInterestCap(FinancialYear.latest), eps)
    }

    @Test
    fun section80CInputCap_subtractsEmployeePfOnlyWhenIncluded() {
        val fy = FinancialYear.latest
        assertEquals(150_000.0, InputLimits.section80CInputCap(0.0, true, fy), eps)
        assertEquals(100_000.0, InputLimits.section80CInputCap(50_000.0, true, fy), eps)
        assertEquals(0.0, InputLimits.section80CInputCap(150_000.0, true, fy), eps)
        assertEquals(0.0, InputLimits.section80CInputCap(600_000.0, true, fy), eps)
        // PF is never capped itself; excluding it from 80C leaves the full manual room.
        assertEquals(150_000.0, InputLimits.section80CInputCap(600_000.0, false, fy), eps)
    }

    @Test
    fun practicalLimits_coverAllUserDataPoints() {
        assertTrue(InputLimits.MAX_ANNUAL_AMOUNT >= 10_000_000.0)
        assertEquals(2_500.0, InputLimits.professionalTaxMax(FinancialYear.latest), eps)
    }
}
