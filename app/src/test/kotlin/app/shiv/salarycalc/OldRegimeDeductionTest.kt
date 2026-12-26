// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryInputs
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxDeductions
import org.junit.Assert.assertEquals
import org.junit.Test

class OldRegimeDeductionTest {
    private val eps = 0.01

    @Test
    fun employerNpsCap_is10PercentInOldRegime_and14PercentInNewRegime() {
        val base =
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                employerNps80CCD2 = 500_000.0,
                professionalTaxAnnual = 0.0,
                includeEmployeePfIn80C = false,
            )
        val newRes = SalaryCalculator.calculate(base.copy(regime = Regime.NEW))
        val oldRes = SalaryCalculator.calculate(base.copy(regime = Regime.OLD))

        // basic = ₹10L; caps: 14% (₹1.4L) new regime, 10% (₹1L) old regime.
        assertEquals(140_000.0, newRes.nps80CCD2Applied, eps)
        assertEquals(100_000.0, oldRes.nps80CCD2Applied, eps)
        // Gross for tax = 20L - 1.2L employer PF = 18.8L; excess employer NPS stays taxable.
        assertEquals(1_665_000.0, newRes.tax.taxableIncome, eps) // 18.8L - 75k - 1.4L
        assertEquals(1_730_000.0, oldRes.tax.taxableIncome, eps) // 18.8L - 50k - 1L

        // Employer NPS exactly at each cap is fully deductible.
        val atNewCap =
            SalaryCalculator.calculate(
                base.copy(regime = Regime.NEW, employerNps80CCD2 = 140_000.0),
            )
        val atOldCap =
            SalaryCalculator.calculate(
                base.copy(regime = Regime.OLD, employerNps80CCD2 = 100_000.0),
            )
        assertEquals(140_000.0, atNewCap.nps80CCD2Applied, eps)
        assertEquals(100_000.0, atOldCap.nps80CCD2Applied, eps)
    }

    @Test
    fun employeePf_isIncludedIn80C_oldRegime_whenToggleIsOn() {
        val base =
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                regime = Regime.OLD,
                professionalTaxAnnual = 0.0,
            )
        // Gross for tax = 18.8L; employee PF = 12% of ₹10L basic = ₹1.2L.
        val withPf = SalaryCalculator.calculate(base)
        assertEquals(1_710_000.0, withPf.tax.taxableIncome, eps) // 18.8L - 50k - 1.2L

        val manualPlusPf =
            SalaryCalculator.calculate(
                base.copy(deductions = TaxDeductions(section80C = 100_000.0)),
            )
        // 1L manual + 1.2L PF = 2.2L, capped at 1.5L -> 18.8L - 50k - 1.5L.
        assertEquals(1_680_000.0, manualPlusPf.tax.taxableIncome, eps)

        val withoutPf = SalaryCalculator.calculate(base.copy(includeEmployeePfIn80C = false))
        assertEquals(1_830_000.0, withoutPf.tax.taxableIncome, eps) // 18.8L - 50k

        val manualOnly =
            SalaryCalculator.calculate(
                base.copy(
                    includeEmployeePfIn80C = false,
                    deductions = TaxDeductions(section80C = 100_000.0),
                ),
            )
        assertEquals(1_730_000.0, manualOnly.tax.taxableIncome, eps) // 18.8L - 50k - 1L

        // Capped PF (₹21,600) also counts toward 80C, and the combined 80C stays capped.
        val cappedPf =
            SalaryCalculator.calculate(
                base.copy(
                    pfCappedAt15k = true,
                    deductions = TaxDeductions(section80C = 140_000.0),
                ),
            )
        // Gross for tax = 20L - 21.6k employer PF = 19,78,400; 1.4L + 21.6k caps at 1.5L.
        assertEquals(1_778_400.0, cappedPf.tax.taxableIncome, eps)
    }

    @Test
    fun employeePf_isNotUsedIn80C_newRegime() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 2_000_000.0,
                    basicPercentOfCtc = 0.50,
                    regime = Regime.NEW,
                    professionalTaxAnnual = 0.0,
                    deductions = TaxDeductions(section80C = 100_000.0),
                ),
            )
        // 18.8L - 75k std = 18.05L; neither employee PF nor 80C reduces new-regime tax.
        assertEquals(1_805_000.0, res.tax.taxableIncome, eps)
    }

    @Test
    fun professionalTax_isDeductibleUnder16iii_onlyWhenSalaried() {
        val old = TaxCalculator.calculate(1_000_000.0, Regime.OLD, professionalTax = 2_400.0)
        assertEquals(947_600.0, old.taxableIncome, eps) // 10L - 50k std - 2.4k PT

        val newRes = TaxCalculator.calculate(1_600_000.0, Regime.NEW, professionalTax = 2_400.0)
        assertEquals(1_522_600.0, newRes.taxableIncome, eps) // 16L - 75k std - 2.4k PT

        // Not salaried -> neither standard deduction nor professional tax applies.
        val oldNotSalaried =
            TaxCalculator.calculate(
                1_000_000.0,
                Regime.OLD,
                salaried = false,
                professionalTax = 2_400.0,
            )
        assertEquals(1_000_000.0, oldNotSalaried.taxableIncome, eps)
        val newNotSalaried =
            TaxCalculator.calculate(
                1_600_000.0,
                Regime.NEW,
                salaried = false,
                professionalTax = 2_400.0,
            )
        assertEquals(1_600_000.0, newNotSalaried.taxableIncome, eps)

        // A negative professional tax entry is ignored rather than increasing taxable income.
        val negative =
            TaxCalculator.calculate(
                1_000_000.0,
                Regime.OLD,
                professionalTax = -5_000.0,
            )
        assertEquals(950_000.0, negative.taxableIncome, eps)

        // The Salary tab applies the same professional-tax deduction in the old regime.
        val salary =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 2_000_000.0,
                    basicPercentOfCtc = 0.50,
                    regime = Regime.OLD,
                    professionalTaxAnnual = 2_400.0,
                ),
            )
        // 18.8L gross for tax - 50k std - 1.2L employee PF in 80C - 2.4k PT.
        assertEquals(1_707_600.0, salary.tax.taxableIncome, eps)
    }

    @Test
    fun section80D_cap_isAgeDependent_andIgnoredInNewRegime() {
        val cfg = TaxData.config(FinancialYear.FY_2026_27).oldRegime
        assertEquals(25_000.0, cfg.cap80DFor(AgeBand.BELOW_60), eps)
        assertEquals(50_000.0, cfg.cap80DFor(AgeBand.SENIOR_60_80), eps)
        assertEquals(50_000.0, cfg.cap80DFor(AgeBand.SUPER_SENIOR_80_PLUS), eps)

        val d = TaxDeductions(section80D = 80_000.0)
        val below =
            TaxCalculator.calculate(
                1_200_000.0,
                Regime.OLD,
                ageBand = AgeBand.BELOW_60,
                deductions = d,
            )
        val senior =
            TaxCalculator.calculate(
                1_200_000.0,
                Regime.OLD,
                ageBand = AgeBand.SENIOR_60_80,
                deductions = d,
            )
        val superSenior =
            TaxCalculator.calculate(
                1_200_000.0,
                Regime.OLD,
                ageBand = AgeBand.SUPER_SENIOR_80_PLUS,
                deductions = d,
            )
        assertEquals(1_125_000.0, below.taxableIncome, eps) // 12L - 50k std - 25k cap
        assertEquals(1_100_000.0, senior.taxableIncome, eps) // 12L - 50k std - 50k cap
        assertEquals(1_100_000.0, superSenior.taxableIncome, eps)

        val belowCap =
            TaxCalculator.calculate(
                1_000_000.0,
                Regime.OLD,
                deductions = TaxDeductions(section80D = 20_000.0),
            )
        assertEquals(930_000.0, belowCap.taxableIncome, eps) // full 20k allowed

        val atCap =
            TaxCalculator.calculate(
                1_000_000.0,
                Regime.OLD,
                deductions = TaxDeductions(section80D = 25_000.0),
            )
        assertEquals(925_000.0, atCap.taxableIncome, eps) // exactly 25k allowed

        val newRegime =
            TaxCalculator.calculate(
                1_600_000.0,
                Regime.NEW,
                deductions = TaxDeductions(section80D = 80_000.0),
            )
        assertEquals(1_525_000.0, newRegime.taxableIncome, eps) // only 75k std
    }

    @Test
    fun seniorAndSuperSeniorExemptionBoundaries_affectSlabTax() {
        val cfg = TaxData.config(FinancialYear.FY_2026_27).oldRegime
        assertEquals(250_000.0, cfg.exemptionFor(AgeBand.BELOW_60), eps)
        assertEquals(300_000.0, cfg.exemptionFor(AgeBand.SENIOR_60_80), eps)
        assertEquals(500_000.0, cfg.exemptionFor(AgeBand.SUPER_SENIOR_80_PLUS), eps)

        fun slabTaxFor(
            gross: Double,
            age: AgeBand,
        ) = TaxCalculator
            .calculate(
                gross,
                Regime.OLD,
                ageBand = age,
                salaried = false,
            ).taxBeforeRebate

        // Below 60: tax starts above ₹2.5L.
        assertEquals(0.0, slabTaxFor(250_000.0, AgeBand.BELOW_60), eps)
        assertEquals(0.5, slabTaxFor(250_010.0, AgeBand.BELOW_60), eps) // 10 * 5%
        assertEquals(2_500.0, slabTaxFor(300_000.0, AgeBand.BELOW_60), eps) // 50k * 5%
        assertEquals(12_500.0, slabTaxFor(500_000.0, AgeBand.BELOW_60), eps) // 2.5L * 5%

        // Senior (60-80): first ₹3L exempt.
        assertEquals(0.0, slabTaxFor(250_010.0, AgeBand.SENIOR_60_80), eps)
        assertEquals(0.0, slabTaxFor(300_000.0, AgeBand.SENIOR_60_80), eps)
        assertEquals(0.5, slabTaxFor(300_010.0, AgeBand.SENIOR_60_80), eps)
        assertEquals(10_000.0, slabTaxFor(500_000.0, AgeBand.SENIOR_60_80), eps) // 2L * 5%

        // Super-senior (80+): first ₹5L exempt, then the 20% slab applies.
        assertEquals(0.0, slabTaxFor(300_010.0, AgeBand.SUPER_SENIOR_80_PLUS), eps)
        assertEquals(0.0, slabTaxFor(500_000.0, AgeBand.SUPER_SENIOR_80_PLUS), eps)
        assertEquals(2.0, slabTaxFor(500_010.0, AgeBand.SUPER_SENIOR_80_PLUS), eps) // 10 * 20%

        // At the old-regime rebate threshold, 87A wipes out the tax; just above it does not.
        val below60At5L = TaxCalculator.calculate(500_000.0, Regime.OLD, salaried = false)
        assertEquals(12_500.0, below60At5L.rebate87A, eps)
        assertEquals(0.0, below60At5L.totalTax, eps)

        val seniorAt5L =
            TaxCalculator.calculate(
                500_000.0,
                Regime.OLD,
                ageBand = AgeBand.SENIOR_60_80,
                salaried = false,
            )
        assertEquals(10_000.0, seniorAt5L.rebate87A, eps)
        assertEquals(0.0, seniorAt5L.totalTax, eps)

        val below60Above5L = TaxCalculator.calculate(500_010.0, Regime.OLD, salaried = false)
        assertEquals(0.0, below60Above5L.rebate87A, eps)
        assertEquals(13_000.0, below60Above5L.totalTax, eps)

        val superSeniorAbove5L =
            TaxCalculator.calculate(
                500_010.0,
                Regime.OLD,
                ageBand = AgeBand.SUPER_SENIOR_80_PLUS,
                salaried = false,
            )
        assertEquals(0.0, superSeniorAbove5L.totalTax, eps)
    }
}
