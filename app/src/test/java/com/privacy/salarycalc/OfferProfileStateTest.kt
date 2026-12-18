package com.privacy.salarycalc

import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.ui.state.OfferProfileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfferProfileStateTest {

    @Test
    fun toOfferProfile_parsesTextFieldsAndMapsDeductions() {
        val state = OfferProfileState(
            ctc = "2000000",
            basicPercent = 40f,
            regime = Regime.OLD,
            metro = false,
            d80c = "100000",
            d80d = "25000",
            dNps1b = "50000",
            dHome = "200000",
            dHra = "120000",
            dOther = "10000"
        )
        val profile = state.toOfferProfile()
        assertEquals(2_000_000.0, profile.annualCtc, 0.01)
        assertEquals(0.40, profile.basicPercentOfCtc, 0.0001)
        assertEquals(Regime.OLD, profile.regime)
        assertFalse(profile.metro)
        assertEquals(100_000.0, profile.deductions.section80C, 0.01)
        assertEquals(25_000.0, profile.deductions.section80D, 0.01)
        assertEquals(50_000.0, profile.deductions.nps80CCD1B, 0.01)
        assertEquals(200_000.0, profile.deductions.homeLoanInterest, 0.01)
        assertEquals(120_000.0, profile.deductions.hraExemption, 0.01)
        assertEquals(10_000.0, profile.deductions.otherDeductions, 0.01)
    }

    @Test
    fun reset_restoresDefaults() {
        val state = OfferProfileState(
            ctc = "1000000",
            basicPercent = 60f,
            regime = Regime.OLD,
            metro = false,
            d80c = "50000",
            d80d = "10000",
            dNps1b = "5000",
            dHome = "20000",
            dHra = "30000",
            dOther = "1000"
        )
        state.reset()
        val defaults = OfferProfileState()
        assertEquals(defaults.ctc, state.ctc)
        assertEquals(defaults.basicPercent, state.basicPercent)
        assertEquals(defaults.regime, state.regime)
        assertEquals(defaults.metro, state.metro)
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
