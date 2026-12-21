package app.shiv.salarycalc

import androidx.compose.runtime.saveable.SaverScope
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorStateTest {

    /** Every input set away from its default, to prove what each reset leaves alone. */
    private fun customisedState(): CalculatorState = CalculatorState(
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

    @Test
    fun resetSalaryInputs_clearsOnlySalaryFields_andKeepsFyAndSharedSettings() {
        val state = customisedState()

        state.resetSalaryInputs()

        assertEquals("", state.ctc)
        assertEquals(50f, state.basicPercent)
        assertTrue(state.metro)
        assertFalse(state.pfCapped)
        assertFalse(state.gratuity)
        assertEquals("", state.employerNps)

        // FY and every shared setting survive the reset, as do the Income Tax inputs.
        assertEquals(FinancialYear.FY_2025_26, state.fy)
        assertEquals(Regime.OLD, state.regime)
        assertEquals(AgeBand.SENIOR_60_80, state.ageBand)
        assertEquals("5000", state.proTax)
        assertEquals("150000", state.d80c)
        assertEquals("25000", state.d80d)
        assertEquals("50000", state.dNps1b)
        assertEquals("200000", state.dHome)
        assertEquals("120000", state.dHra)
        assertEquals("10000", state.dOther)
        assertFalse(state.pfIn80c)
        assertEquals("1800000", state.income)
        assertFalse(state.salaried)
        assertEquals("40000", state.dNps2)
        assertEquals("1000000", state.taxBasic)
        assertEquals("240000", state.hraRent)
        assertEquals("50000", state.c80Ppf)
    }

    @Test
    fun resetTaxInputs_clearsOnlyTaxFields_andKeepsFyAndSharedSettings() {
        val state = customisedState()

        state.resetTaxInputs()

        assertEquals("", state.income)
        assertTrue(state.salaried)
        assertEquals("", state.dNps2)
        assertEquals("", state.taxBasic)
        assertEquals("", state.hraRent)
        assertEquals("", state.hraBasic)
        assertEquals("", state.hraReceived)
        assertTrue(state.hraMetro)
        assertEquals("", state.c80Ppf)
        assertEquals("", state.c80Elss)
        assertEquals("", state.c80Life)
        assertEquals("", state.c80Tuition)
        assertEquals("", state.c80HomePrincipal)
        assertEquals("", state.c80Other)

        // FY and every shared setting survive the reset, as do the Salary inputs.
        assertEquals(FinancialYear.FY_2025_26, state.fy)
        assertEquals(Regime.OLD, state.regime)
        assertEquals(AgeBand.SENIOR_60_80, state.ageBand)
        assertEquals("5000", state.proTax)
        assertEquals("150000", state.d80c)
        assertEquals("25000", state.d80d)
        assertEquals("50000", state.dNps1b)
        assertEquals("200000", state.dHome)
        assertEquals("120000", state.dHra)
        assertEquals("10000", state.dOther)
        assertFalse(state.pfIn80c)
        assertEquals("2000000", state.ctc)
        assertEquals(40f, state.basicPercent)
        assertFalse(state.metro)
        assertTrue(state.pfCapped)
        assertTrue(state.gratuity)
        assertEquals("50000", state.employerNps)
    }

    @Test
    fun saver_roundTripsEveryField() {
        val saver = CalculatorState.saver()
        val state = customisedState()
        val saved = with(saver) { SaverScope { true }.save(state) }
        val restored = requireNotNull(saver.restore(requireNotNull(saved)))

        assertEquals(state.fy, restored.fy)
        assertEquals(state.regime, restored.regime)
        assertEquals(state.ageBand, restored.ageBand)
        assertEquals(state.proTax, restored.proTax)
        assertEquals(state.d80c, restored.d80c)
        assertEquals(state.d80d, restored.d80d)
        assertEquals(state.dNps1b, restored.dNps1b)
        assertEquals(state.dHome, restored.dHome)
        assertEquals(state.dHra, restored.dHra)
        assertEquals(state.dOther, restored.dOther)
        assertEquals(state.pfIn80c, restored.pfIn80c)
        assertEquals(state.ctc, restored.ctc)
        assertEquals(state.basicPercent, restored.basicPercent)
        assertEquals(state.metro, restored.metro)
        assertEquals(state.pfCapped, restored.pfCapped)
        assertEquals(state.gratuity, restored.gratuity)
        assertEquals(state.employerNps, restored.employerNps)
        assertEquals(state.income, restored.income)
        assertEquals(state.salaried, restored.salaried)
        assertEquals(state.dNps2, restored.dNps2)
        assertEquals(state.hraRent, restored.hraRent)
        assertEquals(state.hraBasic, restored.hraBasic)
        assertEquals(state.hraReceived, restored.hraReceived)
        assertEquals(state.hraMetro, restored.hraMetro)
        assertEquals(state.c80Ppf, restored.c80Ppf)
        assertEquals(state.c80Elss, restored.c80Elss)
        assertEquals(state.c80Life, restored.c80Life)
        assertEquals(state.c80Tuition, restored.c80Tuition)
        assertEquals(state.c80HomePrincipal, restored.c80HomePrincipal)
        assertEquals(state.c80Other, restored.c80Other)
        assertEquals(state.taxBasic, restored.taxBasic)
    }

    @Test
    fun saver_restoresTheLegacyPositionalList() {
        // The order written by the old listSaver.
        val legacy = listOf(
            FinancialYear.FY_2025_26.name, Regime.OLD.name, AgeBand.SENIOR_60_80.name, "5000",
            "150000", "25000", "50000", "200000", "120000", "10000", false,
            "2000000", 40f, false, true, true, "50000",
            "1800000", false, "40000",
            "240000", "600000", "300000", false,
            "50000", "20000", "15000", "10000", "25000", "5000",
            "1000000"
        )
        val restored = requireNotNull(CalculatorState.saver().restore(legacy))

        assertEquals(FinancialYear.FY_2025_26, restored.fy)
        assertEquals(Regime.OLD, restored.regime)
        assertEquals("5000", restored.proTax)
        assertEquals("2000000", restored.ctc)
        assertEquals("1000000", restored.taxBasic)
        assertEquals("5000", restored.c80Other)
        assertEquals(false, restored.hraMetro)
    }
}
