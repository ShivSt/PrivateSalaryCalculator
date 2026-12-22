// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryInputs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SalaryCalculatorEdgeCaseTest {
    private val eps = 0.01

    @Test
    fun pfCappedAt15k_usesStatutoryMinimumRegardlessOfBasic() {
        val capped =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 2_000_000.0,
                    basicPercentOfCtc = 0.50,
                    pfCappedAt15k = true,
                ),
            )
        // 12% of ₹15,000 basic = ₹1,800/month = ₹21,600/year for both employee and employer.
        assertEquals(21_600.0, capped.employeePf, eps)
        assertEquals(21_600.0, capped.employerPf, eps)
        assertEquals(
            capped.employeePf,
            SalaryCalculator.employeePf(2_000_000.0, 0.50, true, FinancialYear.latest),
            eps,
        )

        val uncapped =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 2_000_000.0,
                    basicPercentOfCtc = 0.50,
                    pfCappedAt15k = false,
                ),
            )
        // Uncapped PF is 12% of ₹10L basic = ₹1.2L.
        assertEquals(120_000.0, uncapped.employeePf, eps)
        assertTrue(capped.employeePf < uncapped.employeePf)
    }

    @Test
    fun gratuity_toggleAdds4Point81PercentOfBasic_andKeepsCtcBalanced() {
        val off =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 1_500_000.0,
                    basicPercentOfCtc = 0.50,
                    includeGratuity = false,
                ),
            )
        val on =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 1_500_000.0,
                    basicPercentOfCtc = 0.50,
                    includeGratuity = true,
                ),
            )

        assertEquals(0.0, off.gratuity, eps)
        assertEquals(1_410_000.0, off.grossSalary, eps)
        assertEquals(285_000.0, off.specialAllowance, eps)

        // basic = ₹7.5L; gratuity = 4.81% of basic = ₹36,075.
        assertEquals(36_075.0, on.gratuity, eps)
        assertEquals(1_373_925.0, on.grossSalary, eps)
        assertEquals(248_925.0, on.specialAllowance, eps)
        assertEquals(
            on.gratuity,
            on.annualCtc - on.grossSalary - on.employerPf - on.employerNps,
            eps,
        )
        assertTrue(on.annualInHand < off.annualInHand)
    }

    @Test
    fun structureClamped_whenEmployerNpsAndGratuityLeaveNoRoomForAllowance() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 1_000_000.0,
                    basicPercentOfCtc = 0.50,
                    includeGratuity = true,
                    professionalTaxAnnual = 0.0,
                    employerNps80CCD2 = 200_000.0,
                    regime = Regime.NEW,
                ),
            )
        assertTrue(res.structureClamped)
        assertEquals(0.0, res.specialAllowance, eps)
        // Employer PF 60k + gratuity 24,050 + employer NPS 2L leaves ₹7,15,950 cash gross,
        // which cannot cover basic ₹5L + HRA ₹2.5L.
        assertEquals(715_950.0, res.grossSalary, eps)
        assertEquals(70_000.0, res.nps80CCD2Applied, eps) // 14% of ₹5L basic
        // gross for tax = 7,15,950 + 2,00,000 = 9,15,950; taxable = 9,15,950 - 75k - 70k.
        assertEquals(770_950.0, res.tax.taxableIncome, eps)
        listOf(
            res.basic,
            res.hra,
            res.specialAllowance,
            res.employerPf,
            res.employeePf,
            res.gratuity,
            res.employerNps,
            res.grossSalary,
            res.annualInHand,
        ).forEach { assertTrue("component should stay non-negative: $it", it >= 0.0) }
    }

    @Test
    fun employerNps_isPartiallyDeductible_andExcessRemainsTaxable() {
        val base =
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                employerNps80CCD2 = 300_000.0,
                professionalTaxAnnual = 0.0,
                includeEmployeePfIn80C = false,
            )

        val newRes = SalaryCalculator.calculate(base.copy(regime = Regime.NEW))
        // basic = ₹10L; new-regime cap 14% -> only ₹1.4L of ₹3L employer NPS is deductible.
        assertEquals(300_000.0, newRes.employerNps, eps)
        assertEquals(140_000.0, newRes.nps80CCD2Applied, eps)
        // gross for tax = 20L - 1.2L PF = 18.8L; taxable = 18.8L - 75k - 1.4L.
        assertEquals(1_665_000.0, newRes.tax.taxableIncome, eps)

        val oldRes = SalaryCalculator.calculate(base.copy(regime = Regime.OLD))
        // old-regime cap 10% of basic -> only ₹1L deductible.
        assertEquals(100_000.0, oldRes.nps80CCD2Applied, eps)
        // taxable = 18.8L - 50k std - 1L 80CCD(2).
        assertEquals(1_730_000.0, oldRes.tax.taxableIncome, eps)
    }

    @Test
    fun monthlyAndAnnualInHand_totalsAreConsistent() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 2_000_000.0,
                    basicPercentOfCtc = 0.50,
                    regime = Regime.NEW,
                ),
            )
        assertEquals(1_880_000.0, res.grossSalary, eps)
        assertEquals(120_000.0, res.employeePf, eps)
        assertEquals(2_400.0, res.professionalTax, eps)
        assertEquals(166_941.0, res.incomeTax, eps)
        assertEquals(res.incomeTax, res.tax.totalTax, eps)
        assertEquals(
            res.employeePf + res.professionalTax + res.incomeTax,
            res.totalDeductions,
            eps,
        )
        assertEquals(res.grossSalary - res.totalDeductions, res.annualInHand, eps)
        assertEquals(1_590_659.0, res.annualInHand, eps)
        assertEquals(res.annualInHand / 12.0, res.monthlyInHand, eps)
        assertEquals(res.annualInHand, res.monthlyInHand * 12.0, eps)
        assertEquals(res.grossSalary / 12.0, res.monthlyGross, eps)
        assertEquals(res.grossSalary, res.monthlyGross * 12.0, eps)
    }

    @Test
    fun ctcZero_producesZeroTotals_evenWithPfCapGratuityAndProfessionalTax() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 0.0,
                    basicPercentOfCtc = 0.50,
                    pfCappedAt15k = true,
                    includeGratuity = true,
                    professionalTaxAnnual = 2_400.0,
                    employerNps80CCD2 = 50_000.0,
                    regime = Regime.OLD,
                ),
            )
        assertEquals(0.0, res.annualCtc, eps)
        assertEquals(0.0, res.basic, eps)
        assertEquals(0.0, res.hra, eps)
        assertEquals(0.0, res.specialAllowance, eps)
        assertEquals(0.0, res.employerPf, eps)
        assertEquals(0.0, res.employeePf, eps)
        assertEquals(0.0, res.gratuity, eps)
        assertEquals(0.0, res.employerNps, eps)
        assertEquals(0.0, res.grossSalary, eps)
        assertEquals(0.0, res.professionalTax, eps)
        assertEquals(0.0, res.incomeTax, eps)
        assertEquals(0.0, res.totalDeductions, eps)
        assertEquals(0.0, res.annualInHand, eps)
        assertEquals(0.0, res.monthlyInHand, eps)
        assertEquals(0.0, res.monthlyGross, eps)
        assertEquals(0.0, res.nps80CCD2Applied, eps)
        assertEquals(0.0, res.tax.totalTax, eps)

        // Zero (or negative) CTC cannot contribute PF even when the ₹15k cap is selected.
        assertEquals(0.0, SalaryCalculator.employeePf(0.0, 0.50, true, FinancialYear.latest), eps)
        assertEquals(0.0, SalaryCalculator.employeePf(-100_000.0, 0.50, true, FinancialYear.latest), eps)
        assertEquals(0.0, SalaryCalculator.employeePf(0.0, 0.50, false, FinancialYear.latest), eps)
    }
}
