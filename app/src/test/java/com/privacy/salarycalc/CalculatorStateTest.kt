package com.privacy.salarycalc

import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorStateTest {

    @Test
    fun reset_restoresEveryInputToDefaults() {
        val state = CalculatorState(
            fy = FinancialYear.FY_2025_26,
            regime = Regime.OLD,
            ageBand = AgeBand.SENIOR_60_80,
            proTax = "5000",
            d80c = "150000",
            d80d = "25000",
            dNps1b = "50000",
            dHome = "200000",
            dHra = "120000",
            dOther = "10000",
            pfIn80c = false,
            ctc = "2000000",
            basicPercent = 40f,
            metro = false,
            pfCapped = true,
            gratuity = true,
            employerNps = "50000",
            income = "1800000",
            salaried = false,
            dNps2 = "40000",
            taxBasic = "1000000",
            hraRent = "240000",
            hraBasic = "600000",
            hraReceived = "300000",
            hraMetro = false,
            c80Ppf = "50000",
            c80Elss = "20000",
            c80Life = "15000",
            c80Tuition = "10000",
            c80HomePrincipal = "25000",
            c80Other = "5000"
        )

        state.reset()

        val defaults = CalculatorState()
        assertEquals(defaults.fy, state.fy)
        assertEquals(defaults.regime, state.regime)
        assertEquals(defaults.ageBand, state.ageBand)
        assertEquals(defaults.proTax, state.proTax)
        assertEquals(defaults.d80c, state.d80c)
        assertEquals(defaults.d80d, state.d80d)
        assertEquals(defaults.dNps1b, state.dNps1b)
        assertEquals(defaults.dHome, state.dHome)
        assertEquals(defaults.dHra, state.dHra)
        assertEquals(defaults.dOther, state.dOther)
        assertEquals(defaults.pfIn80c, state.pfIn80c)
        assertEquals(defaults.ctc, state.ctc)
        assertEquals(defaults.basicPercent, state.basicPercent)
        assertEquals(defaults.metro, state.metro)
        assertEquals(defaults.pfCapped, state.pfCapped)
        assertEquals(defaults.gratuity, state.gratuity)
        assertEquals(defaults.employerNps, state.employerNps)
        assertEquals(defaults.income, state.income)
        assertEquals(defaults.salaried, state.salaried)
        assertEquals(defaults.dNps2, state.dNps2)
        assertEquals(defaults.taxBasic, state.taxBasic)
        assertEquals(defaults.hraRent, state.hraRent)
        assertEquals(defaults.hraBasic, state.hraBasic)
        assertEquals(defaults.hraReceived, state.hraReceived)
        assertEquals(defaults.hraMetro, state.hraMetro)
        assertEquals(defaults.c80Ppf, state.c80Ppf)
        assertEquals(defaults.c80Elss, state.c80Elss)
        assertEquals(defaults.c80Life, state.c80Life)
        assertEquals(defaults.c80Tuition, state.c80Tuition)
        assertEquals(defaults.c80HomePrincipal, state.c80HomePrincipal)
        assertEquals(defaults.c80Other, state.c80Other)

        // Spot-check literal defaults as a guard against changing both sides accidentally.
        assertEquals("2400", state.proTax)
        assertEquals("", state.ctc)
        assertEquals("", state.income)
        assertEquals("", state.taxBasic)
        assertEquals(50f, state.basicPercent)
        assertTrue(state.metro)
        assertTrue(state.salaried)
        assertFalse(state.gratuity)
        assertEquals("", state.hraRent)
        assertTrue(state.hraMetro)
        assertEquals("", state.c80Ppf)
    }
}
