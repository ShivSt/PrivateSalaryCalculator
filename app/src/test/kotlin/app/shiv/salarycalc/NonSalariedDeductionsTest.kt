// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Regression tests for #207: employee-only benefits must not apply when non-salaried. */
class NonSalariedDeductionsTest {
    private val eps = 1e-6

    private val employeeOnlyDeductions =
        TaxDeductions(
            nps80CCD2 = 120_000.0,
            section80C = 150_000.0,
            section80D = 25_000.0,
            nps80CCD1B = 50_000.0,
            homeLoanInterest = 200_000.0,
            hraExemption = 180_000.0,
            otherDeductions = 50_000.0,
        )

    private val nonEmployeeDeductions =
        employeeOnlyDeductions.copy(nps80CCD2 = 0.0, hraExemption = 0.0)

    @Test
    fun taxCalculator_ignoresEmployerNpsAndHraExemption_whenNotSalaried() {
        for (fy in FinancialYear.entries) {
            for (regime in Regime.entries) {
                val label = "$fy $regime"
                val withEmployeeBenefits =
                    TaxCalculator.calculate(
                        grossIncome = 1_800_000.0,
                        regime = regime,
                        financialYear = fy,
                        deductions = employeeOnlyDeductions,
                        salaried = false,
                        professionalTax = 2_400.0,
                        basicSalary = 600_000.0,
                    )
                val withoutEmployeeBenefits =
                    TaxCalculator.calculate(
                        grossIncome = 1_800_000.0,
                        regime = regime,
                        financialYear = fy,
                        deductions = nonEmployeeDeductions,
                        salaried = false,
                        professionalTax = 2_400.0,
                        basicSalary = 600_000.0,
                    )
                assertEquals("$label totalTax", withoutEmployeeBenefits.totalTax, withEmployeeBenefits.totalTax, eps)
                assertEquals("$label taxableIncome", withoutEmployeeBenefits.taxableIncome, withEmployeeBenefits.taxableIncome, eps)
                assertEquals("$label totalDeductions", withoutEmployeeBenefits.totalDeductions, withEmployeeBenefits.totalDeductions, eps)
                assertEquals("$label applied NPS", 0.0, withEmployeeBenefits.nps80CCD2Applied, eps)
            }
        }
    }

    @Test
    fun projections_excludeEmployeeOnlyBenefits_whenNotSalaried() {
        val nonSalaried =
            CalculatorState(
                salaried = false,
                income = "1800000",
                ctc = "1200000",
                pfIn80c = true,
                d80c = "50000",
                dNps2 = "120000",
                dHra = "180000",
                taxBasic = "600000",
            )
        val deductions = CalculatorProjections.taxDeductions(nonSalaried)
        assertEquals(0.0, deductions.nps80CCD2, eps)
        assertEquals(0.0, deductions.hraExemption, eps)
        assertEquals(50_000.0, deductions.section80C, eps)
        assertEquals(150_000.0, CalculatorProjections.section80CInputCap(nonSalaried), eps)

        val withoutCtc =
            CalculatorState(
                salaried = false,
                income = "1800000",
                pfIn80c = true,
                d80c = "50000",
            )
        assertEquals(
            CalculatorProjections.taxResult(withoutCtc).totalTax,
            CalculatorProjections.taxResult(nonSalaried).totalTax,
            eps,
        )
    }

    @Test
    fun projections_keepEmployeePfIn80C_whenSalaried() {
        val salaried =
            CalculatorState(
                salaried = true,
                ctc = "1200000",
                pfIn80c = true,
                d80c = "10000",
            )
        val deductions = CalculatorProjections.taxDeductions(salaried)
        assertEquals(CalculatorProjections.employeePf(salaried) + 10_000.0, deductions.section80C, eps)
    }
}
