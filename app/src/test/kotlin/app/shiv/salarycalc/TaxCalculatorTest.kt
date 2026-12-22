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
import org.junit.Assert.assertFalse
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

    // ---------- Surcharge marginal relief (#7) ----------

    @Test
    fun newRegime_marginalRelief_around50L() {
        // Below: taxable 49.25L -> no surcharge.
        val below = TaxCalculator.calculate(5_000_000.0, Regime.NEW)
        assertEquals(4_925_000.0, below.taxableIncome, eps)
        assertEquals(0.0, below.surcharge, eps)

        // At: taxable 50L -> no surcharge (the band applies only above 50L).
        val at = TaxCalculator.calculate(5_075_000.0, Regime.NEW)
        assertEquals(5_000_000.0, at.taxableIncome, eps)
        assertEquals(0.0, at.surcharge, eps)
        assertEquals(1_123_200.0, at.totalTax, eps)

        // Just above: taxable 50.1L -> tax 10,83,000; raw 10% surcharge 1,08,300 is
        // capped so tax+surcharge <= tax at 50L (10,80,000) + excess income (10,000).
        val above = TaxCalculator.calculate(5_085_000.0, Regime.NEW)
        assertEquals(1_083_000.0, above.taxAfterRebate, eps)
        assertEquals(7_000.0, above.surcharge, eps)
        assertEquals(1_133_600.0, above.totalTax, eps)

        // Beyond the relief band (taxable 52L): full 10% surcharge applies.
        val beyond = TaxCalculator.calculate(5_275_000.0, Regime.NEW)
        assertEquals(1_140_000.0, beyond.taxAfterRebate, eps)
        assertEquals(114_000.0, beyond.surcharge, eps)
        assertEquals(1_304_160.0, beyond.totalTax, eps)
    }

    @Test
    fun newRegime_marginalRelief_around1Cr() {
        val below = TaxCalculator.calculate(10_065_000.0, Regime.NEW) // taxable 99.9L
        assertEquals(2_577_000.0, below.taxAfterRebate, eps)
        assertEquals(257_700.0, below.surcharge, eps)

        val at = TaxCalculator.calculate(10_075_000.0, Regime.NEW) // taxable 1Cr
        assertEquals(2_580_000.0, at.taxAfterRebate, eps)
        assertEquals(258_000.0, at.surcharge, eps)

        // Taxable 1,00,50,000: cap = 15% surcharge on tax at 1Cr (28,38,000) + 50,000.
        val above = TaxCalculator.calculate(10_125_000.0, Regime.NEW)
        assertEquals(10_050_000.0, above.taxableIncome, eps)
        assertEquals(2_595_000.0, above.taxAfterRebate, eps)
        assertEquals(293_000.0, above.surcharge, eps)
        assertEquals(3_003_520.0, above.totalTax, eps)
    }

    @Test
    fun newRegime_marginalRelief_around2Cr() {
        val below = TaxCalculator.calculate(20_065_000.0, Regime.NEW) // taxable 1,99,90,000
        assertEquals(5_577_000.0, below.taxAfterRebate, eps)
        assertEquals(836_550.0, below.surcharge, eps)

        val at = TaxCalculator.calculate(20_075_000.0, Regime.NEW) // taxable 2Cr
        assertEquals(5_580_000.0, at.taxAfterRebate, eps)
        assertEquals(837_000.0, at.surcharge, eps)

        // Taxable 2,00,20,000: cap = 15% surcharge on tax at 2Cr (64,17,000) + 20,000.
        val above = TaxCalculator.calculate(20_095_000.0, Regime.NEW)
        assertEquals(20_020_000.0, above.taxableIncome, eps)
        assertEquals(5_586_000.0, above.taxAfterRebate, eps)
        assertEquals(851_000.0, above.surcharge, eps)
        assertEquals(6_694_480.0, above.totalTax, eps)
    }

    @Test
    fun newRegime_surchargeStaysCappedAt25Percent_above5Cr() {
        // New regime never reaches 37%: above 5Cr the effective rate stays 25%.
        val at = TaxCalculator.calculate(50_075_000.0, Regime.NEW) // taxable 5Cr
        assertEquals(14_580_000.0, at.taxAfterRebate, eps)
        assertEquals(3_645_000.0, at.surcharge, eps)
        assertEquals(18_954_000.0, at.totalTax, eps)

        val above = TaxCalculator.calculate(50_085_000.0, Regime.NEW) // taxable 5,00,10,000
        assertEquals(14_583_000.0, above.taxAfterRebate, eps)
        assertEquals(3_645_750.0, above.surcharge, eps)
        assertEquals(18_957_900.0, above.totalTax, eps)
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
    fun fy2026_27_configMatchesFinanceAct2026() {
        val cfg = TaxData.config(FinancialYear.FY_2026_27)
        assertEquals("Finance Act 2026", cfg.financeAct)
        assertEquals("December 2026", cfg.taxDataUpdated)

        val nr = cfg.newRegime
        assertEquals(75_000.0, nr.standardDeduction, eps)
        assertEquals(1_200_000.0, nr.rebateTaxableLimit, eps)
        assertEquals(60_000.0, nr.rebateMaxAmount, eps)
        assertEquals(0.14, nr.npsEmployerCapRate, eps)
        assertEquals(
            listOf(
                400_000.0 to 0.0,
                800_000.0 to 0.05,
                1_200_000.0 to 0.10,
                1_600_000.0 to 0.15,
                2_000_000.0 to 0.20,
                2_400_000.0 to 0.25,
                null to 0.30,
            ),
            nr.slabs.map { it.upTo to it.rate },
        )

        val or = cfg.oldRegime
        assertEquals(50_000.0, or.standardDeduction, eps)
        assertEquals(500_000.0, or.rebateTaxableLimit, eps)
        assertEquals(12_500.0, or.rebateMaxAmount, eps)
        assertEquals(250_000.0, or.exemptionBelow60, eps)
        assertEquals(300_000.0, or.exemptionSenior, eps)
        assertEquals(500_000.0, or.exemptionSuperSenior, eps)
        assertEquals(
            listOf(500_000.0 to 0.05, 1_000_000.0 to 0.20, null to 0.30),
            or.upperBrackets.map { it.upTo to it.rate },
        )
        assertEquals(150_000.0, or.cap80C, eps)
        assertEquals(50_000.0, or.cap80CCD1B, eps)
        assertEquals(25_000.0, or.cap80D, eps)
        assertEquals(50_000.0, or.cap80DSenior, eps)
        assertEquals(200_000.0, or.capHomeLoanInterest, eps)
        assertEquals(0.10, or.npsEmployerCapRate, eps)

        assertEquals(0.04, cfg.cessRate, eps)
        assertEquals(
            listOf(
                5_000_000.0 to 0.10,
                10_000_000.0 to 0.15,
                20_000_000.0 to 0.25,
                50_000_000.0 to 0.37,
            ),
            cfg.surchargeBands.map { it.incomeAbove to it.rate },
        )
        assertEquals(0.25, cfg.newRegimeSurchargeCap, eps)
    }

    @Test
    fun fy2025_26_configHasItsOwnFinanceActLabel() {
        val cfg = TaxData.config(FinancialYear.FY_2025_26)
        assertEquals("Finance Act 2025", cfg.financeAct)
        assertEquals("December 2026", cfg.taxDataUpdated)
    }

    @Test
    fun fy2026_27_newRegime_16L() {
        val r = TaxCalculator.calculate(1_600_000.0, Regime.NEW, FinancialYear.FY_2026_27)
        assertEquals(108_750.0, r.taxAfterRebate, eps)
        assertEquals(113_100.0, r.totalTax, eps)
    }

    @Test
    fun fy2026_27_oldRegime_10L() {
        val r = TaxCalculator.calculate(1_000_000.0, Regime.OLD, FinancialYear.FY_2026_27)
        assertEquals(102_500.0, r.taxBeforeRebate, eps)
        assertEquals(106_600.0, r.totalTax, eps)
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
    fun oldRegime_80D_isCappedAt25k_below60() {
        val d = TaxDeductions(section80D = 80_000.0)
        val r = TaxCalculator.calculate(1_000_000.0, Regime.OLD, deductions = d)
        assertEquals(925_000.0, r.taxableIncome, eps) // 10L - 50k std - 25k cap
    }

    @Test
    fun oldRegime_80D_isCappedAt50k_seniorAndSuperSenior() {
        val d = TaxDeductions(section80D = 80_000.0)
        for (band in listOf(AgeBand.SENIOR_60_80, AgeBand.SUPER_SENIOR_80_PLUS)) {
            val r =
                TaxCalculator.calculate(
                    1_200_000.0,
                    Regime.OLD,
                    ageBand = band,
                    deductions = d,
                )
            assertEquals(1_100_000.0, r.taxableIncome, eps) // 12L - 50k std - 50k cap
        }
    }

    @Test
    fun oldRegime_80D_belowCap_countsInFull() {
        val d = TaxDeductions(section80D = 20_000.0)
        val r = TaxCalculator.calculate(1_000_000.0, Regime.OLD, deductions = d)
        assertEquals(930_000.0, r.taxableIncome, eps) // 10L - 50k std - 20k
    }

    @Test
    fun oldRegime_seniorCitizenHigherExemption() {
        val below = TaxCalculator.calculate(1_000_000.0, Regime.OLD, ageBand = AgeBand.BELOW_60)
        val senior = TaxCalculator.calculate(1_000_000.0, Regime.OLD, ageBand = AgeBand.SENIOR_60_80)
        assertTrue(senior.totalTax < below.totalTax)
    }

    @Test
    fun oldRegime_marginalRelief_around50L() {
        val below = TaxCalculator.calculate(4_990_000.0, Regime.OLD) // taxable 49.4L
        assertEquals(4_940_000.0, below.taxableIncome, eps)
        assertEquals(0.0, below.surcharge, eps)

        val at = TaxCalculator.calculate(5_050_000.0, Regime.OLD) // taxable 50L
        assertEquals(1_312_500.0, at.taxAfterRebate, eps)
        assertEquals(0.0, at.surcharge, eps)
        assertEquals(1_365_000.0, at.totalTax, eps)

        // Taxable 50.1L: cap = tax at 50L (13,12,500) + 10,000 = 13,22,500.
        val above = TaxCalculator.calculate(5_060_000.0, Regime.OLD)
        assertEquals(1_315_500.0, above.taxAfterRebate, eps)
        assertEquals(7_000.0, above.surcharge, eps)
        assertEquals(1_375_400.0, above.totalTax, eps)
    }

    @Test
    fun oldRegime_marginalRelief_around1Cr() {
        val below = TaxCalculator.calculate(10_040_000.0, Regime.OLD) // taxable 99.9L
        assertEquals(2_809_500.0, below.taxAfterRebate, eps)
        assertEquals(280_950.0, below.surcharge, eps)

        val at = TaxCalculator.calculate(10_050_000.0, Regime.OLD) // taxable 1Cr
        assertEquals(2_812_500.0, at.taxAfterRebate, eps)
        assertEquals(281_250.0, at.surcharge, eps)
        assertEquals(3_217_500.0, at.totalTax, eps)

        // Taxable 1,01,00,000: cap = 10% surcharge on tax at 1Cr (30,93,750) + 1,00,000.
        val above = TaxCalculator.calculate(10_150_000.0, Regime.OLD)
        assertEquals(10_100_000.0, above.taxableIncome, eps)
        assertEquals(2_842_500.0, above.taxAfterRebate, eps)
        assertEquals(351_250.0, above.surcharge, eps)
        assertEquals(3_321_500.0, above.totalTax, eps)
    }

    @Test
    fun oldRegime_marginalRelief_around2Cr() {
        val below = TaxCalculator.calculate(20_040_000.0, Regime.OLD) // taxable 1,99,90,000
        assertEquals(5_809_500.0, below.taxAfterRebate, eps)
        assertEquals(871_425.0, below.surcharge, eps)

        val at = TaxCalculator.calculate(20_050_000.0, Regime.OLD) // taxable 2Cr
        assertEquals(5_812_500.0, at.taxAfterRebate, eps)
        assertEquals(871_875.0, at.surcharge, eps)
        assertEquals(6_951_750.0, at.totalTax, eps)

        // Taxable 2,01,00,000: cap = 15% surcharge on tax at 2Cr (66,84,375) + 1,00,000.
        val above = TaxCalculator.calculate(20_150_000.0, Regime.OLD)
        assertEquals(20_100_000.0, above.taxableIncome, eps)
        assertEquals(5_842_500.0, above.taxAfterRebate, eps)
        assertEquals(941_875.0, above.surcharge, eps)
        assertEquals(7_055_750.0, above.totalTax, eps)
    }

    @Test
    fun oldRegime_marginalRelief_around5Cr() {
        val below = TaxCalculator.calculate(50_040_000.0, Regime.OLD) // taxable 4,99,90,000
        assertEquals(14_809_500.0, below.taxAfterRebate, eps)
        assertEquals(3_702_375.0, below.surcharge, eps)

        val at = TaxCalculator.calculate(50_050_000.0, Regime.OLD) // taxable 5Cr
        assertEquals(14_812_500.0, at.taxAfterRebate, eps)
        assertEquals(3_703_125.0, at.surcharge, eps)
        assertEquals(19_256_250.0, at.totalTax, eps)

        // Taxable 5,00,50,000: cap = 25% surcharge on tax at 5Cr (1,85,15,625) + 50,000.
        val above = TaxCalculator.calculate(50_100_000.0, Regime.OLD)
        assertEquals(50_050_000.0, above.taxableIncome, eps)
        assertEquals(14_827_500.0, above.taxAfterRebate, eps)
        assertEquals(3_738_125.0, above.surcharge, eps)
        assertEquals(19_308_250.0, above.totalTax, eps)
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
        val r =
            TaxCalculator.calculate(
                1_000_000.0,
                Regime.OLD,
                salaried = false,
                professionalTax = 2_400.0,
            )
        assertEquals(1_000_000.0, r.taxableIncome, eps)
    }

    // ---------- Salary breakdown ----------

    @Test
    fun salary_breakdown_addsUp() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(annualCtc = 1_200_000.0, regime = Regime.NEW),
            )
        assertEquals(
            res.annualCtc,
            res.grossSalary + res.employerPf + res.gratuity + res.employerNps,
            eps,
        )
        assertEquals(res.grossSalary, res.basic + res.hra + res.specialAllowance, eps)
        assertEquals(0.0, res.incomeTax, eps) // 12L new regime -> no tax after rebate
    }

    @Test
    fun salary_structureClamped_clampsSpecialAllowanceToZero() {
        // Basic 60% + metro HRA 30% = 90% of CTC, while employer PF (7.2%) and gratuity
        // (4.81% of basic) leave only 89.914% as cash gross -> the split doesn't fit.
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 1_000_000.0,
                    basicPercentOfCtc = 0.60,
                    metro = true,
                    includeGratuity = true,
                    regime = Regime.NEW,
                ),
            )
        assertTrue(res.structureClamped)
        assertEquals(0.0, res.specialAllowance, eps)
        listOf(
            res.basic,
            res.hra,
            res.specialAllowance,
            res.employerPf,
            res.employeePf,
            res.gratuity,
            res.employerNps,
            res.grossSalary,
        ).forEach { assertTrue("negative component: $it", it >= 0.0) }
    }

    @Test
    fun salary_defaultStructure_isNotClamped() {
        val res = SalaryCalculator.calculate(SalaryInputs(annualCtc = 1_000_000.0))
        assertFalse(res.structureClamped)
        assertTrue(res.specialAllowance > 0.0)
        assertEquals(res.grossSalary, res.basic + res.hra + res.specialAllowance, eps)
    }

    @Test
    fun salary_employerNps_isCarvedFromCtc_andCapped() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 2_000_000.0,
                    basicPercentOfCtc = 0.50,
                    employerNps80CCD2 = 200_000.0,
                    regime = Regime.NEW,
                ),
            )
        assertEquals(200_000.0, res.employerNps, eps)
        // basic = 10L, new-regime cap 14% => 1.4L deductible
        assertEquals(140_000.0, res.nps80CCD2Applied, eps)
    }

    @Test
    fun salary_oldRegime_employerNps_isCappedAt10PercentOfBasic() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(
                    annualCtc = 2_000_000.0,
                    basicPercentOfCtc = 0.50,
                    employerNps80CCD2 = 200_000.0,
                    regime = Regime.OLD,
                    professionalTaxAnnual = 0.0,
                    includeEmployeePfIn80C = false,
                ),
            )
        // basic = ₹10L; old-regime cap 10% => ₹1L deductible (new regime stays 14%)
        assertEquals(100_000.0, res.nps80CCD2Applied, eps)
        // taxable = 20L - 1.2L employer PF - 50k std - 1L NPS = 17.3L
        assertEquals(1_730_000.0, res.tax.taxableIncome, eps)
    }

    @Test
    fun salary_oldRegime_employeePf_isAddedTo80C_andCapped() {
        val base =
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                regime = Regime.OLD,
                professionalTaxAnnual = 0.0,
            )
        // gross for tax = 20L - 1.2L employer PF = 18.8L; employee PF = 12% of 10L = 1.2L

        val withPf = SalaryCalculator.calculate(base)
        // 18.8L - 50k std - 1.2L 80C = 17.1L
        assertEquals(1_710_000.0, withPf.tax.taxableIncome, eps)

        val manualPlusPf =
            SalaryCalculator.calculate(
                base.copy(deductions = TaxDeductions(section80C = 100_000.0)),
            )
        // 1L manual + 1.2L PF = 2.2L, capped at 1.5L -> 18.8L - 50k - 1.5L = 16.8L
        assertEquals(1_680_000.0, manualPlusPf.tax.taxableIncome, eps)

        val withoutPf = SalaryCalculator.calculate(base.copy(includeEmployeePfIn80C = false))
        // standard deduction only: 18.8L - 50k = 18.3L
        assertEquals(1_830_000.0, withoutPf.tax.taxableIncome, eps)
    }

    @Test
    fun salary_newRegime_ignores80C() {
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
        // 18.8L gross - 75k std = 18.05L; neither PF nor 80C applies in the new regime
        assertEquals(1_805_000.0, res.tax.taxableIncome, eps)
    }

    @Test
    fun salary_professionalTaxReducesTaxableIncome() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(annualCtc = 2_000_000.0, regime = Regime.NEW, professionalTaxAnnual = 2_400.0),
            )
        // gross 18.8L - 75k std - 2.4k PT
        assertEquals(1_802_600.0, res.tax.taxableIncome, eps)
    }

    @Test
    fun employeePf_helper_matchesSalaryBreakdown() {
        val normal =
            SalaryCalculator.calculate(
                SalaryInputs(annualCtc = 2_000_000.0, basicPercentOfCtc = 0.50),
            )
        assertEquals(normal.employeePf, SalaryCalculator.employeePf(2_000_000.0, 0.50, false, FinancialYear.latest), eps)

        val capped =
            SalaryCalculator.calculate(
                SalaryInputs(annualCtc = 2_000_000.0, basicPercentOfCtc = 0.50, pfCappedAt15k = true),
            )
        assertEquals(21_600.0, capped.employeePf, eps)
        assertEquals(capped.employeePf, SalaryCalculator.employeePf(2_000_000.0, 0.50, true, FinancialYear.latest), eps)
    }

    @Test
    fun salary_and_taxTabs_agree_withSharedInputs() {
        val inputs =
            SalaryInputs(
                annualCtc = 2_000_000.0,
                basicPercentOfCtc = 0.50,
                regime = Regime.OLD,
                professionalTaxAnnual = 2_400.0,
                includeEmployeePfIn80C = true,
                deductions = TaxDeductions(section80C = 50_000.0, section80D = 25_000.0),
            )
        val salary = SalaryCalculator.calculate(inputs)

        // Income Tax tab: same shared fields + gross income = the salary's gross for tax.
        val pf = SalaryCalculator.employeePf(2_000_000.0, 0.50, false, FinancialYear.latest)
        assertEquals(salary.employeePf, pf, eps)
        val direct =
            TaxCalculator.calculate(
                grossIncome = salary.grossSalary + salary.employerNps,
                regime = Regime.OLD,
                financialYear = inputs.financialYear,
                ageBand = inputs.ageBand,
                deductions =
                    TaxDeductions(
                        nps80CCD2 = salary.nps80CCD2Applied,
                        section80C = 50_000.0 + pf,
                        section80D = 25_000.0,
                    ),
                salaried = true,
                professionalTax = 2_400.0,
            )
        assertEquals(salary.tax.taxableIncome, direct.taxableIncome, eps)
        assertEquals(salary.tax.totalTax, direct.totalTax, eps)
    }

    @Test
    fun salary_inHand_isPositiveAndBelowGross() {
        val res =
            SalaryCalculator.calculate(
                SalaryInputs(annualCtc = 2_000_000.0, regime = Regime.NEW),
            )
        assertTrue(res.annualInHand > 0)
        assertTrue(res.annualInHand < res.grossSalary)
    }
}
