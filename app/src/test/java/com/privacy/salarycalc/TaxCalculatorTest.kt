package com.privacy.salarycalc

import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.logic.TaxCalculator
import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.SalaryInputs
import com.privacy.salarycalc.model.TaxDeductions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaxCalculatorTest {

    private val eps = 1.0

    // ---------- New regime ----------

    @Test
    fun newRegime_noTaxUpTo_12_75L_dueToRebate() {
        val r = TaxCalculator.calculate(1_275_000.0, Regime.NEW)
        assertEquals(0.0, r.totalTax, eps)
        assertEquals(1_200_000.0, r.taxableIncome, eps)
    }

    @Test
    fun newRegime_marginalRelief_justAboveThreshold() {
        val r = TaxCalculator.calculate(1_300_000.0, Regime.NEW)
        assertEquals(25_000.0, r.taxAfterRebate, eps)
        assertEquals(26_000.0, r.totalTax, eps)
    }

    @Test
    fun newRegime_16L() {
        val r = TaxCalculator.calculate(1_600_000.0, Regime.NEW)
        assertEquals(108_750.0, r.taxAfterRebate, eps)
        assertEquals(113_100.0, r.totalTax, eps)
    }

    @Test
    fun newRegime_20L() {
        val r = TaxCalculator.calculate(2_000_000.0, Regime.NEW)
        assertEquals(185_000.0, r.taxAfterRebate, eps)
        assertEquals(192_400.0, r.totalTax, eps)
    }

    @Test
    fun newRegime_surchargeAbove50L() {
        val r = TaxCalculator.calculate(6_000_000.0, Regime.NEW)
        assertEquals(1_357_500.0, r.taxAfterRebate, eps)
        assertEquals(135_750.0, r.surcharge, eps)
        assertEquals(1_552_980.0, r.totalTax, eps)
    }

    // ---------- 80CCD(2): employer NPS, both regimes ----------

    @Test
    fun nps80CCD2_reducesTaxableIncome_inNewRegime() {
        val d = TaxDeductions(nps80CCD2 = 200_000.0)
        val r = TaxCalculator.calculate(2_000_000.0, Regime.NEW, deductions = d)
        // taxable = 20L - 75k std - 2L NPS = 17.25L
        assertEquals(1_725_000.0, r.taxableIncome, eps)
    }

    @Test
    fun nps80CCD2_reducesTaxableIncome_inOldRegime() {
        val d = TaxDeductions(nps80CCD2 = 100_000.0)
        val withNps = TaxCalculator.calculate(1_500_000.0, Regime.OLD, deductions = d)
        val without = TaxCalculator.calculate(1_500_000.0, Regime.OLD)
        assertTrue(withNps.totalTax < without.totalTax)
    }

    // ---------- Financial year selection ----------

    @Test
    fun fy2026_27_matches2025_26_forNow() {
        val a = TaxCalculator.calculate(1_600_000.0, Regime.NEW, FinancialYear.FY_2025_26)
        val b = TaxCalculator.calculate(1_600_000.0, Regime.NEW, FinancialYear.FY_2026_27)
        assertEquals(a.totalTax, b.totalTax, eps)
    }

    // ---------- Old regime ----------

    @Test
    fun oldRegime_10L_noDeductions() {
        val r = TaxCalculator.calculate(1_000_000.0, Regime.OLD)
        assertEquals(102_500.0, r.taxBeforeRebate, eps)
        assertEquals(106_600.0, r.totalTax, eps)
    }

    @Test
    fun oldRegime_rebateUpTo5L() {
        val r = TaxCalculator.calculate(550_000.0, Regime.OLD)
        assertEquals(0.0, r.totalTax, eps)
    }

    @Test
    fun oldRegime_deductionsReduceTaxableIncome() {
        val d = TaxDeductions(section80C = 150_000.0, section80D = 25_000.0)
        val r = TaxCalculator.calculate(1_000_000.0, Regime.OLD, deductions = d)
        assertEquals(775_000.0, r.taxableIncome, eps) // 10L - 50k - 150k - 25k
    }

    @Test
    fun oldRegime_80C_isCappedAt150k() {
        val d = TaxDeductions(section80C = 500_000.0)
        val r = TaxCalculator.calculate(1_000_000.0, Regime.OLD, deductions = d)
        assertEquals(800_000.0, r.taxableIncome, eps) // only 1.5L counts
    }

    @Test
    fun oldRegime_seniorCitizenHigherExemption() {
        val below = TaxCalculator.calculate(1_000_000.0, Regime.OLD, ageBand = AgeBand.BELOW_60)
        val senior = TaxCalculator.calculate(1_000_000.0, Regime.OLD, ageBand = AgeBand.SENIOR_60_80)
        assertTrue(senior.totalTax < below.totalTax)
    }

    // ---------- Professional tax u/s 16(iii) ----------

    @Test
    fun oldRegime_professionalTax_isDeductedFromSalaryIncome() {
        val r = TaxCalculator.calculate(1_000_000.0, Regime.OLD, professionalTax = 2_400.0)
        // 10L - 50k std - 2.4k PT
        assertEquals(947_600.0, r.taxableIncome, eps)
    }

    @Test
    fun newRegime_professionalTax_isDeductedFromSalaryIncome() {
        val r = TaxCalculator.calculate(1_600_000.0, Regime.NEW, professionalTax = 2_400.0)
        // 16L - 75k std - 2.4k PT
        assertEquals(1_522_600.0, r.taxableIncome, eps)
    }

    @Test
    fun professionalTax_ignored_whenNotSalaried() {
        val r = TaxCalculator.calculate(
            1_000_000.0, Regime.OLD, salaried = false, professionalTax = 2_400.0
        )
        assertEquals(1_000_000.0, r.taxableIncome, eps)
    }

    // ---------- Salary breakdown ----------

    @Test
    fun salary_breakdown_addsUp() {
        val res = SalaryCalculator.calculate(
            SalaryInputs(annualCtc = 1_200_000.0, regime = Regime.NEW)
        )
        assertEquals(
            res.annualCtc,
            res.grossSalary + res.employerPf + res.gratuity + res.employerNps,
            eps
        )
        assertEquals(res.grossSalary, res.basic + res.hra + res.specialAllowance, eps)
        assertEquals(0.0, res.incomeTax, eps) // 12L new regime -> no tax after rebate
    }

    @Test
    fun salary_employerNps_isCarvedFromCtc_andCapped() {
        val res = SalaryCalculator.calculate(
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                employerNps80CCD2 = 200_000.0,
                regime = Regime.NEW
            )
        )
        assertEquals(200_000.0, res.employerNps, eps)
        // basic = 10L, new-regime cap 14% => 1.4L deductible
        assertEquals(140_000.0, res.nps80CCD2Applied, eps)
    }

    @Test
    fun salary_oldRegime_employerNps_isCappedAt10PercentOfBasic() {
        val res = SalaryCalculator.calculate(
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                employerNps80CCD2 = 200_000.0,
                regime = Regime.OLD,
                professionalTaxAnnual = 0.0,
                includeEmployeePfIn80C = false
            )
        )
        // basic = ₹10L; old-regime cap 10% => ₹1L deductible (new regime stays 14%)
        assertEquals(100_000.0, res.nps80CCD2Applied, eps)
        // taxable = 20L - 1.2L employer PF - 50k std - 1L NPS = 17.3L
        assertEquals(1_730_000.0, res.tax.taxableIncome, eps)
    }

    @Test
    fun salary_oldRegime_employeePf_isAddedTo80C_andCapped() {
        val base = SalaryInputs(
            annualCtc = 2_000_000.0,
            basicPercentOfCtc = 0.50,
            regime = Regime.OLD,
            professionalTaxAnnual = 0.0
        )
        // gross for tax = 20L - 1.2L employer PF = 18.8L; employee PF = 12% of 10L = 1.2L

        val withPf = SalaryCalculator.calculate(base)
        // 18.8L - 50k std - 1.2L 80C = 17.1L
        assertEquals(1_710_000.0, withPf.tax.taxableIncome, eps)

        val manualPlusPf = SalaryCalculator.calculate(
            base.copy(deductions = TaxDeductions(section80C = 100_000.0))
        )
        // 1L manual + 1.2L PF = 2.2L, capped at 1.5L -> 18.8L - 50k - 1.5L = 16.8L
        assertEquals(1_680_000.0, manualPlusPf.tax.taxableIncome, eps)

        val withoutPf = SalaryCalculator.calculate(base.copy(includeEmployeePfIn80C = false))
        // standard deduction only: 18.8L - 50k = 18.3L
        assertEquals(1_830_000.0, withoutPf.tax.taxableIncome, eps)
    }

    @Test
    fun salary_newRegime_ignores80C() {
        val res = SalaryCalculator.calculate(
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                regime = Regime.NEW,
                professionalTaxAnnual = 0.0,
                deductions = TaxDeductions(section80C = 100_000.0)
            )
        )
        // 18.8L gross - 75k std = 18.05L; neither PF nor 80C applies in the new regime
        assertEquals(1_805_000.0, res.tax.taxableIncome, eps)
    }

    @Test
    fun salary_professionalTaxReducesTaxableIncome() {
        val res = SalaryCalculator.calculate(
            SalaryInputs(annualCtc = 2_000_000.0, regime = Regime.NEW, professionalTaxAnnual = 2_400.0)
        )
        // gross 18.8L - 75k std - 2.4k PT
        assertEquals(1_802_600.0, res.tax.taxableIncome, eps)
    }

    @Test
    fun employeePf_helper_matchesSalaryBreakdown() {
        val normal = SalaryCalculator.calculate(
            SalaryInputs(annualCtc = 2_000_000.0, basicPercentOfCtc = 0.50)
        )
        assertEquals(normal.employeePf, SalaryCalculator.employeePf(2_000_000.0, 0.50, false), eps)

        val capped = SalaryCalculator.calculate(
            SalaryInputs(annualCtc = 2_000_000.0, basicPercentOfCtc = 0.50, pfCappedAt15k = true)
        )
        assertEquals(21_600.0, capped.employeePf, eps)
        assertEquals(capped.employeePf, SalaryCalculator.employeePf(2_000_000.0, 0.50, true), eps)
    }

    @Test
    fun salary_and_taxTabs_agree_withSharedInputs() {
        val inputs = SalaryInputs(
            annualCtc = 2_000_000.0,
            basicPercentOfCtc = 0.50,
            regime = Regime.OLD,
            professionalTaxAnnual = 2_400.0,
            includeEmployeePfIn80C = true,
            deductions = TaxDeductions(section80C = 50_000.0, section80D = 25_000.0)
        )
        val salary = SalaryCalculator.calculate(inputs)

        // Income Tax tab: same shared fields + gross income = the salary's gross for tax.
        val pf = SalaryCalculator.employeePf(2_000_000.0, 0.50, false)
        assertEquals(salary.employeePf, pf, eps)
        val direct = TaxCalculator.calculate(
            grossIncome = salary.grossSalary + salary.employerNps,
            regime = Regime.OLD,
            financialYear = inputs.financialYear,
            ageBand = inputs.ageBand,
            deductions = TaxDeductions(
                nps80CCD2 = salary.nps80CCD2Applied,
                section80C = 50_000.0 + pf,
                section80D = 25_000.0
            ),
            salaried = true,
            professionalTax = 2_400.0
        )
        assertEquals(salary.tax.taxableIncome, direct.taxableIncome, eps)
        assertEquals(salary.tax.totalTax, direct.totalTax, eps)
    }

    @Test
    fun salary_inHand_isPositiveAndBelowGross() {
        val res = SalaryCalculator.calculate(
            SalaryInputs(annualCtc = 2_000_000.0, regime = Regime.NEW)
        )
        assertTrue(res.annualInHand > 0)
        assertTrue(res.annualInHand < res.grossSalary)
    }
}
