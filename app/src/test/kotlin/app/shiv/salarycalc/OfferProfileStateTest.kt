// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.runtime.saveable.SaverScope
import app.shiv.salarycalc.logic.OfferComparer
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.AppDefaults
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.OfferProfile
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.state.OfferProfileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfferProfileStateTest {
    @Test
    fun toOfferProfile_parsesTextFieldsAndMapsDeductions() {
        val state =
            OfferProfileState(
                ctc = "2000000",
                basicPercent = 40f,
                regime = Regime.OLD,
                metro = false,
                employerNps = "50000",
                d80c = "100000",
                d80d = "25000",
                dNps1b = "50000",
                dHome = "200000",
                dHra = "120000",
                dOther = "10000",
            )
        val profile = state.toOfferProfile(SalaryAssumptions())
        assertEquals(2_000_000.0, profile.annualCtc, 0.01)
        assertEquals(0.40, profile.basicPercentOfCtc, 0.0001)
        assertEquals(Regime.OLD, profile.regime)
        assertFalse(profile.metro)
        assertEquals(50_000.0, profile.employerNps80CCD2, 0.01)
        // Employee PF is 12% of 40% of 20L = ₹96,000, so the manual 80C cap is ₹54,000.
        assertEquals(54_000.0, profile.deductions.section80C, 0.01)
        assertEquals(25_000.0, profile.deductions.section80D, 0.01)
        assertEquals(50_000.0, profile.deductions.nps80CCD1B, 0.01)
        assertEquals(200_000.0, profile.deductions.homeLoanInterest, 0.01)
        assertEquals(120_000.0, profile.deductions.hraExemption, 0.01)
        assertEquals(10_000.0, profile.deductions.otherDeductions, 0.01)
    }

    @Test
    fun toOfferProfile_newRegime_preservesHiddenOldDeductionsInStateButNotInProfile() {
        val state =
            OfferProfileState(
                ctc = "2000000",
                basicPercent = 50f,
                regime = Regime.NEW,
                metro = true,
                d80c = "100000",
                d80d = "25000",
                dNps1b = "50000",
                dHome = "200000",
                dHra = "120000",
                dOther = "10000",
            )

        val newProfile = state.toOfferProfile(SalaryAssumptions())
        assertEquals(Regime.NEW, newProfile.regime)
        assertZeroDeductions(newProfile.deductions)

        // Hidden Old-regime entries stay on the state object while on the New Regime.
        assertEquals("100000", state.d80c)
        assertEquals("25000", state.d80d)
        assertEquals("50000", state.dNps1b)
        assertEquals("200000", state.dHome)
        assertEquals("120000", state.dHra)
        assertEquals("10000", state.dOther)

        // Switching back to Old Regime restores the preserved entries for the profile.
        state.regime = Regime.OLD
        val oldProfile = state.toOfferProfile(SalaryAssumptions())
        // At 50% basic the employee PF is ₹1.2L, leaving ₹30,000 of manual 80C room.
        assertEquals(30_000.0, oldProfile.deductions.section80C, 0.01)
        assertEquals(25_000.0, oldProfile.deductions.section80D, 0.01)
        assertEquals(50_000.0, oldProfile.deductions.nps80CCD1B, 0.01)
        assertEquals(200_000.0, oldProfile.deductions.homeLoanInterest, 0.01)
        assertEquals(120_000.0, oldProfile.deductions.hraExemption, 0.01)
        assertEquals(10_000.0, oldProfile.deductions.otherDeductions, 0.01)
    }

    @Test
    fun offerProfile_toSalaryInputs_stripsOldDeductionsOnNewRegime_butKeepsEmployerNps() {
        val oldOnly =
            TaxDeductions(
                section80C = 100_000.0,
                section80D = 25_000.0,
                nps80CCD1B = 50_000.0,
                homeLoanInterest = 200_000.0,
                hraExemption = 120_000.0,
                otherDeductions = 10_000.0,
            )
        val newInputs =
            OfferProfile(
                annualCtc = 2_000_000.0,
                regime = Regime.NEW,
                deductions = oldOnly,
            ).toSalaryInputs(SalaryAssumptions())
        assertZeroDeductions(newInputs.deductions)

        // Employer NPS 80CCD(2) is allowed under both regimes and must not be stripped.
        val withEmployerNps = oldOnly.copy(nps80CCD2 = 50_000.0)
        val newWithNps =
            OfferProfile(
                annualCtc = 2_000_000.0,
                regime = Regime.NEW,
                deductions = withEmployerNps,
            ).toSalaryInputs(SalaryAssumptions())
        assertEquals(50_000.0, newWithNps.deductions.nps80CCD2, 0.01)
        assertEquals(0.0, newWithNps.deductions.section80C, 0.01)

        val oldInputs =
            OfferProfile(
                annualCtc = 2_000_000.0,
                regime = Regime.OLD,
                deductions = oldOnly,
            ).toSalaryInputs(SalaryAssumptions())
        assertEquals(100_000.0, oldInputs.deductions.section80C, 0.01)
        assertEquals(25_000.0, oldInputs.deductions.section80D, 0.01)
        assertEquals(50_000.0, oldInputs.deductions.nps80CCD1B, 0.01)
        assertEquals(200_000.0, oldInputs.deductions.homeLoanInterest, 0.01)
        assertEquals(120_000.0, oldInputs.deductions.hraExemption, 0.01)
        assertEquals(10_000.0, oldInputs.deductions.otherDeductions, 0.01)

        // Stale Old-regime deductions must not change a New-regime comparison result.
        val clean =
            OfferComparer
                .evaluate(
                    OfferProfile(annualCtc = 2_000_000.0, regime = Regime.NEW),
                    SalaryAssumptions(),
                ).result
        val withStale =
            OfferComparer
                .evaluate(
                    OfferProfile(
                        annualCtc = 2_000_000.0,
                        regime = Regime.NEW,
                        deductions = oldOnly,
                    ),
                    SalaryAssumptions(),
                ).result
        assertEquals(clean.incomeTax, withStale.incomeTax, 0.01)
        assertEquals(clean.annualInHand, withStale.annualInHand, 0.01)
        assertEquals(0.0, withStale.tax.section80CApplied, 0.01)
    }

    @Test
    fun toSalaryInputs_carriesSharedSalaryTabAssumptions() {
        val assumptions =
            SalaryAssumptions(
                financialYear = FinancialYear.FY_2025_26,
                pfCappedAt15k = true,
                includeGratuity = true,
                professionalTaxAnnual = 1200.0,
                ageBand = AgeBand.SUPER_SENIOR_80_PLUS,
                includeEmployeePfIn80C = false,
            )
        val inputs = OfferProfile(annualCtc = 2_000_000.0).toSalaryInputs(assumptions)

        assertEquals(FinancialYear.FY_2025_26, inputs.financialYear)
        assertTrue(inputs.pfCappedAt15k)
        assertTrue(inputs.includeGratuity)
        assertEquals(1200.0, inputs.professionalTaxAnnual, 0.01)
        assertEquals(AgeBand.SUPER_SENIOR_80_PLUS, inputs.ageBand)
        assertFalse(inputs.includeEmployeePfIn80C)
    }

    @Test
    fun toOfferProfile_clampsDeductionsToSharedAssumptions() {
        val state =
            OfferProfileState(
                ctc = "2000000",
                regime = Regime.OLD,
                d80c = "150000",
                d80d = "50000",
            )
        // Below 60: 80D is capped at ₹25,000 and 80C leaves room for employee PF.
        val below60 = state.toOfferProfile(SalaryAssumptions(ageBand = AgeBand.BELOW_60))
        assertEquals(25_000.0, below60.deductions.section80D, 0.01)
        assertEquals(30_000.0, below60.deductions.section80C, 0.01)

        // Senior: 80D cap rises, and excluding PF from 80C frees the full ₹1.5L.
        val senior =
            state.toOfferProfile(
                SalaryAssumptions(
                    ageBand = AgeBand.SENIOR_60_80,
                    includeEmployeePfIn80C = false,
                ),
            )
        assertEquals(50_000.0, senior.deductions.section80D, 0.01)
        assertEquals(150_000.0, senior.deductions.section80C, 0.01)
    }

    private fun assertZeroDeductions(d: TaxDeductions) {
        assertEquals(0.0, d.section80C, 0.01)
        assertEquals(0.0, d.section80D, 0.01)
        assertEquals(0.0, d.nps80CCD1B, 0.01)
        assertEquals(0.0, d.homeLoanInterest, 0.01)
        assertEquals(0.0, d.hraExemption, 0.01)
        assertEquals(0.0, d.otherDeductions, 0.01)
    }

    @Test
    fun saver_roundTripsEveryField() {
        val saver = OfferProfileState.saver()
        val state =
            OfferProfileState(
                ctc = "2000000",
                basicPercent = 40f,
                regime = Regime.OLD,
                metro = false,
                employerNps = "50000",
                d80c = "100000",
                d80d = "25000",
                dNps1b = "50000",
                dHome = "200000",
                dHra = "120000",
                dOther = "10000",
            )
        val saved = with(saver) { SaverScope { true }.save(state) }
        val restored = requireNotNull(saver.restore(requireNotNull(saved)))

        assertEquals(state.ctc, restored.ctc)
        assertEquals(state.basicPercent, restored.basicPercent)
        assertEquals(state.regime, restored.regime)
        assertEquals(state.metro, restored.metro)
        assertEquals(state.employerNps, restored.employerNps)
        assertEquals(state.d80c, restored.d80c)
        assertEquals(state.d80d, restored.d80d)
        assertEquals(state.dNps1b, restored.dNps1b)
        assertEquals(state.dHome, restored.dHome)
        assertEquals(state.dHra, restored.dHra)
        assertEquals(state.dOther, restored.dOther)
    }

    @Test
    fun defaults_useAppDefaults() {
        val defaults = OfferProfileState.defaults()
        assertEquals(AppDefaults.BASIC_PERCENT, defaults.basicPercent)
        assertEquals(AppDefaults.METRO, defaults.metro)
    }

    @Test
    fun reset_restoresDefaults() {
        val state =
            OfferProfileState(
                ctc = "1000000",
                basicPercent = 60f,
                regime = Regime.OLD,
                metro = false,
                employerNps = "50000",
                d80c = "50000",
                d80d = "10000",
                dNps1b = "5000",
                dHome = "20000",
                dHra = "30000",
                dOther = "1000",
            )
        state.reset()
        val defaults = OfferProfileState()
        assertEquals(defaults.ctc, state.ctc)
        assertEquals(defaults.basicPercent, state.basicPercent)
        assertEquals(defaults.regime, state.regime)
        assertEquals(defaults.metro, state.metro)
        assertEquals(defaults.employerNps, state.employerNps)
        assertEquals(defaults.d80c, state.d80c)
        assertEquals(defaults.d80d, state.d80d)
        assertEquals(defaults.dNps1b, state.dNps1b)
        assertEquals(defaults.dHome, state.dHome)
        assertEquals(defaults.dHra, state.dHra)
        assertEquals(defaults.dOther, state.dOther)
        assertEquals("", state.ctc)
        assertEquals(50f, state.basicPercent)
        assertEquals(Regime.NEW, state.regime)
        assertTrue(state.metro)
    }
}
