// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.EmployerType
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Government vs private employer NPS 80CCD(2) cap (s.124 / s.80CCD(2)), Tax tab only (#206). */
class EmployerTypeCapTest {
    private val eps = 1e-6

    @Test
    fun taxCalculator_governmentGets14PercentOfBasicPlusDaInBothRegimes() {
        for (fy in FinancialYear.entries) {
            for (regime in Regime.entries) {
                val label = "$fy $regime"
                val tax =
                    TaxCalculator.calculate(
                        grossIncome = 2_000_000.0,
                        regime = regime,
                        financialYear = fy,
                        deductions = TaxDeductions(nps80CCD2 = 250_000.0),
                        basicSalary = 1_000_000.0 + 200_000.0,
                        employerType = EmployerType.GOVERNMENT,
                    )
                // 14% of (basic 10L + DA 2L) = ₹1,68,000, below the ₹2,50,000 contribution.
                assertEquals("$label applied NPS", 168_000.0, tax.nps80CCD2Applied, eps)
            }
        }
    }

    @Test
    fun taxCalculator_privateGets14PercentNewAnd10PercentOldOfBasicOnly() {
        for (fy in FinancialYear.entries) {
            val newTax =
                TaxCalculator.calculate(
                    grossIncome = 2_000_000.0,
                    regime = Regime.NEW,
                    financialYear = fy,
                    deductions = TaxDeductions(nps80CCD2 = 250_000.0),
                    basicSalary = 1_000_000.0,
                    employerType = EmployerType.PRIVATE,
                )
            val oldTax =
                TaxCalculator.calculate(
                    grossIncome = 2_000_000.0,
                    regime = Regime.OLD,
                    financialYear = fy,
                    deductions = TaxDeductions(nps80CCD2 = 250_000.0),
                    basicSalary = 1_000_000.0,
                    employerType = EmployerType.PRIVATE,
                )
            assertEquals("$fy private New applied NPS", 140_000.0, newTax.nps80CCD2Applied, eps)
            assertEquals("$fy private Old applied NPS", 100_000.0, oldTax.nps80CCD2Applied, eps)
        }
    }

    @Test
    fun inputLimits_governmentRateIs14PercentInOldRegime() {
        for (fy in FinancialYear.entries) {
            assertEquals(14, InputLimits.employerNpsRatePercent(Regime.NEW, fy, EmployerType.PRIVATE))
            assertEquals(14, InputLimits.employerNpsRatePercent(Regime.NEW, fy, EmployerType.GOVERNMENT))
            assertEquals(10, InputLimits.employerNpsRatePercent(Regime.OLD, fy, EmployerType.PRIVATE))
            assertEquals(14, InputLimits.employerNpsRatePercent(Regime.OLD, fy, EmployerType.GOVERNMENT))
            assertEquals(
                168_000.0,
                InputLimits.employerNpsCap(1_200_000.0, Regime.OLD, fy, EmployerType.GOVERNMENT),
                eps,
            )
        }
    }

    @Test
    fun projections_includeDaOnlyForGovernmentAndPassEmployerTypeToTaxCalculator() {
        val common =
            CalculatorState(
                regime = Regime.OLD,
                salaried = true,
                income = "2000000",
                taxBasic = "1000000",
                dNps2 = "250000",
            )
        val government =
            CalculatorState(
                regime = Regime.OLD,
                salaried = true,
                income = "2000000",
                taxBasic = "1000000",
                taxDa = "200000",
                employerType = EmployerType.GOVERNMENT,
                dNps2 = "250000",
            )
        assertEquals(1_200_000.0, CalculatorProjections.npsBasic(government), eps)
        assertEquals(168_000.0, CalculatorProjections.taxEmployerNpsCap(government), eps)
        assertEquals(14, CalculatorProjections.employerNpsRatePercent(government))
        assertEquals(168_000.0, CalculatorProjections.taxResult(government).nps80CCD2Applied, eps)

        assertEquals(1_000_000.0, CalculatorProjections.npsBasic(common), eps)
        assertEquals(100_000.0, CalculatorProjections.taxEmployerNpsCap(common), eps)
        assertEquals(10, CalculatorProjections.employerNpsRatePercent(common))
        assertEquals(100_000.0, CalculatorProjections.taxResult(common).nps80CCD2Applied, eps)
    }
}
