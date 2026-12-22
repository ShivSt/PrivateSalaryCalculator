// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Test

class CapCalculationTest {
    private val eps = 0.01

    // ---------- Employer NPS 80CCD(2): 14% New / 10% Old of basic ----------

    @Test
    fun taxCalculator_capsEmployerNpsAt14PercentOfBasic_newRegime() {
        val basic = 1_000_000.0
        val gross = 2_000_000.0
        val cap = 140_000.0

        val atCap =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.NEW,
                deductions = TaxDeductions(nps80CCD2 = cap),
                salaried = true,
                professionalTax = 0.0,
                basicSalary = basic,
            )
        assertEquals(cap, atCap.nps80CCD2Applied, eps)
        assertEquals(1_785_000.0, atCap.taxableIncome, eps) // 20L - 75k std - 1.4L

        val belowCap =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.NEW,
                deductions = TaxDeductions(nps80CCD2 = 100_000.0),
                salaried = true,
                professionalTax = 0.0,
                basicSalary = basic,
            )
        assertEquals(100_000.0, belowCap.nps80CCD2Applied, eps)
        assertEquals(1_825_000.0, belowCap.taxableIncome, eps) // 20L - 75k - 1L

        val overCap =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.NEW,
                deductions = TaxDeductions(nps80CCD2 = 500_000.0),
                salaried = true,
                professionalTax = 0.0,
                basicSalary = basic,
            )
        assertEquals(cap, overCap.nps80CCD2Applied, eps)
        // The excess above the cap stays taxable, so tax matches the at-cap result.
        assertEquals(atCap.taxableIncome, overCap.taxableIncome, eps)
        assertEquals(atCap.totalTax, overCap.totalTax, eps)
    }

    @Test
    fun taxCalculator_capsEmployerNpsAt10PercentOfBasic_oldRegime() {
        val basic = 1_000_000.0
        val gross = 2_000_000.0
        val cap = 100_000.0

        val atCap =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.OLD,
                deductions = TaxDeductions(nps80CCD2 = cap),
                salaried = true,
                professionalTax = 0.0,
                basicSalary = basic,
            )
        assertEquals(cap, atCap.nps80CCD2Applied, eps)
        assertEquals(1_850_000.0, atCap.taxableIncome, eps) // 20L - 50k std - 1L

        val overCap =
            TaxCalculator.calculate(
                grossIncome = gross,
                regime = Regime.OLD,
                deductions = TaxDeductions(nps80CCD2 = 500_000.0),
                salaried = true,
                professionalTax = 0.0,
                basicSalary = basic,
            )
        assertEquals(cap, overCap.nps80CCD2Applied, eps)
        assertEquals(atCap.taxableIncome, overCap.taxableIncome, eps)
        assertEquals(atCap.totalTax, overCap.totalTax, eps)
    }

    @Test
    fun taxCalculator_zeroBasic_blocksEmployerNpsDeduction() {
        val r =
            TaxCalculator.calculate(
                grossIncome = 2_000_000.0,
                regime = Regime.NEW,
                deductions = TaxDeductions(nps80CCD2 = 200_000.0),
                salaried = true,
                professionalTax = 0.0,
                basicSalary = 0.0,
            )
        assertEquals(0.0, r.nps80CCD2Applied, eps)
        assertEquals(1_925_000.0, r.taxableIncome, eps) // only 75k standard deduction
    }

    // ---------- 80C: combined cap of ₹1.5L, PF contribution itself uncapped ----------

    @Test
    fun taxCalculator_reportsApplied80C_andCapsExcess() {
        val below =
            TaxCalculator.calculate(
                grossIncome = 1_000_000.0,
                regime = Regime.OLD,
                deductions = TaxDeductions(section80C = 100_000.0),
                salaried = true,
                professionalTax = 0.0,
            )
        assertEquals(100_000.0, below.section80CApplied, eps)
        assertEquals(850_000.0, below.taxableIncome, eps)

        val over =
            TaxCalculator.calculate(
                grossIncome = 1_000_000.0,
                regime = Regime.OLD,
                deductions = TaxDeductions(section80C = 500_000.0),
                salaried = true,
                professionalTax = 0.0,
            )
        assertEquals(150_000.0, over.section80CApplied, eps)
        assertEquals(800_000.0, over.taxableIncome, eps)

        val newRegime =
            TaxCalculator.calculate(
                grossIncome = 1_000_000.0,
                regime = Regime.NEW,
                deductions = TaxDeductions(section80C = 500_000.0),
                salaried = true,
                professionalTax = 0.0,
            )
        assertEquals(0.0, newRegime.section80CApplied, eps)
        assertEquals(925_000.0, newRegime.taxableIncome, eps)
    }

    @Test
    fun salaryCalculator_employeePfAbove150k_isFullyDeductedFromCash_but80CIsCapped() {
        val base =
            app.shiv.salarycalc.model.SalaryInputs(
                annualCtc = 10_000_000.0,
                basicPercentOfCtc = 0.50,
                regime = Regime.OLD,
                professionalTaxAnnual = 2_400.0,
                includeEmployeePfIn80C = true,
            )
        // Basic = 50L; employee & employer PF = 12% of 50L = 6L each (> ₹1.5L).
        val withPf =
            app.shiv.salarycalc.logic.SalaryCalculator
                .calculate(base)
        assertEquals(600_000.0, withPf.employeePf, eps)
        assertEquals(600_000.0, withPf.employerPf, eps)
        assertEquals(150_000.0, withPf.tax.section80CApplied, eps)
        // Gross for tax = 1Cr - 6L employer PF = 94L; taxable = 94L - 50k std - 1.5L - 2.4k.
        assertEquals(9_400_000.0, withPf.grossForTax, eps)
        assertEquals(9_197_600.0, withPf.tax.taxableIncome, eps)

        // Adding manual 80C cannot increase the 80C deduction once PF already fills the cap.
        val withManual =
            app.shiv.salarycalc.logic.SalaryCalculator.calculate(
                base.copy(deductions = TaxDeductions(section80C = 100_000.0)),
            )
        assertEquals(150_000.0, withManual.tax.section80CApplied, eps)
        assertEquals(withPf.tax.taxableIncome, withManual.tax.taxableIncome, eps)
        assertEquals(withPf.incomeTax, withManual.incomeTax, eps)
        assertEquals(withPf.annualInHand, withManual.annualInHand, eps)

        val withoutPfIn80C =
            app.shiv.salarycalc.logic.SalaryCalculator.calculate(
                base.copy(includeEmployeePfIn80C = false),
            )
        assertEquals(0.0, withoutPfIn80C.tax.section80CApplied, eps)
        // 94L - 50k std - 2.4k PT.
        assertEquals(9_347_600.0, withoutPfIn80C.tax.taxableIncome, eps)
        // Employee PF is still fully deducted from cash take-home.
        assertEquals(600_000.0, withoutPfIn80C.employeePf, eps)

        val manualOnly =
            app.shiv.salarycalc.logic.SalaryCalculator.calculate(
                base.copy(
                    includeEmployeePfIn80C = false,
                    deductions = TaxDeductions(section80C = 100_000.0),
                ),
            )
        assertEquals(100_000.0, manualOnly.tax.section80CApplied, eps)
        assertEquals(9_247_600.0, manualOnly.tax.taxableIncome, eps)

        val newRegime =
            app.shiv.salarycalc.logic.SalaryCalculator.calculate(
                base.copy(regime = Regime.NEW, deductions = TaxDeductions(section80C = 100_000.0)),
            )
        assertEquals(0.0, newRegime.tax.section80CApplied, eps)
        // 94L - 75k std - 2.4k PT.
        assertEquals(9_322_600.0, newRegime.tax.taxableIncome, eps)
    }

    // ---------- Projections used by the tabs: field caps and defensive clamping ----------

    @Test
    fun projections_computePerFieldCaps_andClampRestoredOverCapValues() {
        val state =
            CalculatorState(
                fy = FinancialYear.FY_2026_27,
                regime = Regime.OLD,
                ageBand = AgeBand.BELOW_60,
                proTax = "5000",
                d80c = "100000",
                d80d = "80000",
                dNps1b = "80000",
                dHome = "300000",
                dHra = "999999",
                dOther = "2000000000",
                pfIn80c = true,
                ctc = "2000000",
                basicPercent = 50f,
                metro = true,
                pfCapped = false,
                gratuity = false,
                employerNps = "500000",
                dNps2 = "500000",
            )

        assertEquals(1_000_000.0, CalculatorProjections.salaryBasic(state), eps)
        assertEquals(500_000.0, CalculatorProjections.salaryHra(state), eps)
        assertEquals(120_000.0, CalculatorProjections.employeePf(state), eps)
        assertEquals(100_000.0, CalculatorProjections.salaryEmployerNpsCap(state), eps)
        assertEquals(100_000.0, CalculatorProjections.taxEmployerNpsCap(state), eps)
        assertEquals(30_000.0, CalculatorProjections.section80CInputCap(state), eps)
        assertEquals(2_500.0, CalculatorProjections.professionalTaxInput(state), eps)
        assertEquals(500_000.0, CalculatorProjections.hraExemptionInputCap(state), eps)

        val salaryInputs = CalculatorProjections.salaryInputs(state)
        assertEquals(2_000_000.0, salaryInputs.annualCtc, eps)
        assertEquals(100_000.0, salaryInputs.employerNps80CCD2, eps)
        assertEquals(2_500.0, salaryInputs.professionalTaxAnnual, eps)
        assertEquals(30_000.0, salaryInputs.deductions.section80C, eps)
        assertEquals(25_000.0, salaryInputs.deductions.section80D, eps)
        assertEquals(50_000.0, salaryInputs.deductions.nps80CCD1B, eps)
        assertEquals(200_000.0, salaryInputs.deductions.homeLoanInterest, eps)
        assertEquals(500_000.0, salaryInputs.deductions.hraExemption, eps)
        assertEquals(1_000_000_000.0, salaryInputs.deductions.otherDeductions, eps)

        val taxDeductions = CalculatorProjections.taxDeductions(state)
        assertEquals(100_000.0, taxDeductions.nps80CCD2, eps)
        assertEquals(150_000.0, taxDeductions.section80C, eps) // 30k manual + 120k PF
        assertEquals(25_000.0, taxDeductions.section80D, eps)
        assertEquals(50_000.0, taxDeductions.nps80CCD1B, eps)
        assertEquals(200_000.0, taxDeductions.homeLoanInterest, eps)
        assertEquals(500_000.0, taxDeductions.hraExemption, eps)
        assertEquals(1_000_000_000.0, taxDeductions.otherDeductions, eps)
    }

    @Test
    fun projections_taxBasicOverrideAndRegimeCaps() {
        val state =
            CalculatorState(
                fy = FinancialYear.FY_2026_27,
                regime = Regime.NEW,
                ctc = "2000000",
                basicPercent = 50f,
                taxBasic = "2000000",
            )
        // Salary-tab basic is ₹10L, but the Tax-tab override is ₹20L.
        assertEquals(2_000_000.0, CalculatorProjections.npsBasic(state), eps)
        assertEquals(280_000.0, CalculatorProjections.taxEmployerNpsCap(state), eps) // 14% new
        assertEquals(
            200_000.0,
            CalculatorProjections.taxEmployerNpsCap(state, Regime.OLD),
            eps,
        ) // 10% old
        assertEquals(140_000.0, CalculatorProjections.salaryEmployerNpsCap(state), eps)

        // A blank override falls back to the Salary-tab basic.
        state.taxBasic = ""
        assertEquals(1_000_000.0, CalculatorProjections.npsBasic(state), eps)
        assertEquals(140_000.0, CalculatorProjections.taxEmployerNpsCap(state), eps)
    }

    @Test
    fun projections_clampCtcAndZero80CRoomWhenPfExceedsCap() {
        val hugeCtc = CalculatorState(ctc = "2000000000")
        assertEquals(1_000_000_000.0, CalculatorProjections.salaryCtc(hugeCtc), eps)

        val highPf =
            CalculatorState(
                fy = FinancialYear.FY_2026_27,
                regime = Regime.OLD,
                ctc = "10000000",
                basicPercent = 50f,
                pfIn80c = true,
                d80c = "100000",
            )
        assertEquals(600_000.0, CalculatorProjections.employeePf(highPf), eps)
        assertEquals(0.0, CalculatorProjections.section80CInputCap(highPf), eps)
        assertEquals(0.0, CalculatorProjections.salaryInputs(highPf).deductions.section80C, eps)
        assertEquals(150_000.0, CalculatorProjections.taxDeductions(highPf).section80C, eps)
    }
}
