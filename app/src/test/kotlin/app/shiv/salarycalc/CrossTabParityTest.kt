// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxResult
import app.shiv.salarycalc.ui.amountToInputText
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cross-tab parity across the full user-specified income matrix. Salary inputs are CTC-based
 * while the Income Tax tab takes gross salary income, so the equivalent Tax-tab gross is
 * the Salary result's `grossForTax` (cash gross + employer NPS). The Salary tab assumes a
 * salaried employee, so parity is checked with the Tax tab's salaried toggle on; Tax-tab
 * calculations without salaried deductions are exercised separately below.
 */
class CrossTabParityTest {
    private val eps = 0.01

    private val incomeMatrix =
        listOf(
            150_000.0, // 150k
            250_000.0, // 250k
            500_000.0, // 500k
            800_000.0, // 800k
            1_250_000.0, // 12.5L
            1_500_000.0, // 15L
            1_800_000.0, // 18L
            2_000_000.0, // 20L
            2_500_000.0, // 25L
            3_000_000.0, // 30L
            3_500_000.0, // 35L
            4_000_000.0, // 40L
            5_000_000.0, // 50L
            6_000_000.0, // 60L
            7_000_000.0, // 70L
            8_000_000.0, // 80L
            10_000_000.0, // 1Cr
        )

    private fun salaryState(
        ctc: Double,
        regime: Regime,
        fy: FinancialYear = FinancialYear.FY_2026_27,
        ageBand: AgeBand = AgeBand.BELOW_60,
        proTax: String = "2400",
        pfIn80c: Boolean = true,
        d80c: String = "",
        d80d: String = "",
        dNps1b: String = "",
        dHome: String = "",
        dHra: String = "",
        dOther: String = "",
        employerNps: String = "",
        taxBasic: String = "",
    ): CalculatorState =
        CalculatorState(
            fy = fy,
            regime = regime,
            ageBand = ageBand,
            proTax = proTax,
            d80c = d80c,
            d80d = d80d,
            dNps1b = dNps1b,
            dHome = dHome,
            dHra = dHra,
            dOther = dOther,
            pfIn80c = pfIn80c,
            ctc = ctc.toLong().toString(),
            basicPercent = 50f,
            metro = true,
            pfCapped = false,
            gratuity = false,
            employerNps = employerNps,
            income = "",
            salaried = true,
            dNps2 = employerNps,
            taxBasic = taxBasic,
        )

    private fun taxStateFor(
        salaryState: CalculatorState,
        grossIncome: Double,
        salaried: Boolean = true,
    ): CalculatorState =
        CalculatorState(
            fy = salaryState.fy,
            regime = salaryState.regime,
            ageBand = salaryState.ageBand,
            proTax = salaryState.proTax,
            d80c = salaryState.d80c,
            d80d = salaryState.d80d,
            dNps1b = salaryState.dNps1b,
            dHome = salaryState.dHome,
            dHra = salaryState.dHra,
            dOther = salaryState.dOther,
            pfIn80c = salaryState.pfIn80c,
            ctc = salaryState.ctc,
            basicPercent = salaryState.basicPercent,
            metro = salaryState.metro,
            pfCapped = salaryState.pfCapped,
            gratuity = salaryState.gratuity,
            employerNps = salaryState.employerNps,
            income = amountToInputText(grossIncome),
            salaried = salaried,
            dNps2 = salaryState.employerNps,
            taxBasic = salaryState.taxBasic,
        )

    private fun assertTaxParity(
        label: String,
        expected: TaxResult,
        actual: TaxResult,
    ) {
        assertEquals("$label gross", expected.grossIncome, actual.grossIncome, eps)
        assertEquals("$label totalTax", expected.totalTax, actual.totalTax, eps)
        assertEquals("$label taxableIncome", expected.taxableIncome, actual.taxableIncome, eps)
        assertEquals("$label taxBeforeRebate", expected.taxBeforeRebate, actual.taxBeforeRebate, eps)
        assertEquals("$label rebate87A", expected.rebate87A, actual.rebate87A, eps)
        assertEquals("$label taxAfterRebate", expected.taxAfterRebate, actual.taxAfterRebate, eps)
        assertEquals("$label surcharge", expected.surcharge, actual.surcharge, eps)
        assertEquals("$label cess", expected.cess, actual.cess, eps)
        assertEquals(
            "$label standardDeduction",
            expected.standardDeduction,
            actual.standardDeduction,
            eps,
        )
        assertEquals(
            "$label totalDeductions",
            expected.totalDeductions,
            actual.totalDeductions,
            eps,
        )
        assertEquals(
            "$label nps80CCD2Applied",
            expected.nps80CCD2Applied,
            actual.nps80CCD2Applied,
            eps,
        )
        assertEquals(
            "$label section80CApplied",
            expected.section80CApplied,
            actual.section80CApplied,
            eps,
        )
    }

    @Test
    fun salaryAndTaxTabs_matchAtEveryMatrixPoint_bothRegimes() {
        for (ctc in incomeMatrix) {
            for (regime in Regime.entries) {
                val label = "ctc=$ctc regime=$regime"
                val sState = salaryState(ctc, regime)
                val salary = SalaryCalculator.calculate(CalculatorProjections.salaryInputs(sState))
                val tState = taxStateFor(sState, salary.grossForTax, salaried = true)
                val tax = CalculatorProjections.taxResult(tState)

                assertTaxParity(label, salary.tax, tax)
                assertEquals("$label income tax", salary.incomeTax, tax.totalTax, eps)
                assertEquals(
                    "$label grossForTax",
                    salary.grossSalary + salary.employerNps,
                    salary.grossForTax,
                    eps,
                )
                assertTrue("$label tax must be non-negative", tax.totalTax >= 0.0)
                assertTrue("$label tax must not exceed gross", tax.totalTax <= tax.grossIncome + eps)
            }
        }
    }

    @Test
    fun salaryAndTaxTabs_matchAtEveryMatrixPoint_withDeductionsAndEmployerNps() {
        for (ctc in incomeMatrix) {
            for (regime in Regime.entries) {
                val label = "ctc=$ctc regime=$regime"

                val probe = salaryState(ctc, regime)
                val npsCap = CalculatorProjections.salaryEmployerNpsCap(probe)
                val hra = CalculatorProjections.salaryHra(probe)
                val hraEntry = minOf(120_000.0, hra / 2.0).toLong().toString()

                // At the cap for every field, with max old-regime deductions.
                val atCapState =
                    salaryState(
                        ctc = ctc,
                        regime = regime,
                        d80c = "150000",
                        d80d = "25000",
                        dNps1b = "50000",
                        dHome = "200000",
                        dHra = hraEntry,
                        dOther = "10000",
                        employerNps = amountToInputText(npsCap),
                    )
                val salaryAtCap =
                    SalaryCalculator.calculate(
                        CalculatorProjections.salaryInputs(atCapState),
                    )
                val taxAtCap =
                    CalculatorProjections.taxResult(
                        taxStateFor(atCapState, salaryAtCap.grossForTax, salaried = true),
                    )
                assertTaxParity("$label at-cap", salaryAtCap.tax, taxAtCap)
                assertEquals(
                    "$label nps applied at cap",
                    npsCap,
                    salaryAtCap.nps80CCD2Applied,
                    eps,
                )
                if (regime == Regime.OLD) {
                    assertEquals(
                        "$label 80C applied capped",
                        150_000.0,
                        salaryAtCap.tax.section80CApplied,
                        eps,
                    )
                } else {
                    assertEquals(0.0, salaryAtCap.tax.section80CApplied, eps)
                }

                // Deliberately over-cap raw entries must still be capped identically in both tabs.
                val overCapState =
                    salaryState(
                        ctc = ctc,
                        regime = regime,
                        d80c = "500000",
                        d80d = "80000",
                        dNps1b = "80000",
                        dHome = "300000",
                        dHra = "99999999",
                        dOther = "10000",
                        employerNps = amountToInputText(npsCap * 2.0 + 1_000.0),
                    )
                val salaryOver =
                    SalaryCalculator.calculate(
                        CalculatorProjections.salaryInputs(overCapState),
                    )
                val taxOver =
                    CalculatorProjections.taxResult(
                        taxStateFor(overCapState, salaryOver.grossForTax, salaried = true),
                    )
                assertTaxParity("$label over-cap", salaryOver.tax, taxOver)
                assertEquals(
                    "$label over-cap nps applied",
                    npsCap,
                    salaryOver.nps80CCD2Applied,
                    eps,
                )
                assertEquals(
                    "$label over-cap employer NPS carved from CTC",
                    npsCap,
                    salaryOver.employerNps,
                    eps,
                )
                if (regime == Regime.OLD) {
                    assertEquals(150_000.0, salaryOver.tax.section80CApplied, eps)
                } else {
                    assertEquals(0.0, salaryOver.tax.section80CApplied, eps)
                }
            }
        }
    }

    @Test
    fun taxTab_directGrossAtEveryMatrixPoint_withAndWithoutSalariedDeductions() {
        val cfg = TaxData.config(FinancialYear.FY_2026_27)
        for (value in incomeMatrix) {
            for (regime in Regime.entries) {
                for (salaried in listOf(true, false)) {
                    val label = "income=$value regime=$regime salaried=$salaried"
                    val state =
                        CalculatorState(
                            fy = FinancialYear.FY_2026_27,
                            regime = regime,
                            proTax = "2400",
                            income = amountToInputText(value),
                            salaried = salaried,
                        )
                    val result = CalculatorProjections.taxResult(state)
                    val baseStd =
                        when (regime) {
                            Regime.NEW -> cfg.newRegime.standardDeduction
                            Regime.OLD -> cfg.oldRegime.standardDeduction
                        }
                    val expectedStd = if (salaried) baseStd else 0.0
                    val expectedDeductions = expectedStd + if (salaried) 2_400.0 else 0.0

                    assertEquals("$label gross", value, result.grossIncome, eps)
                    assertEquals("$label std", expectedStd, result.standardDeduction, eps)
                    assertEquals(
                        "$label total deductions",
                        expectedDeductions,
                        result.totalDeductions,
                        eps,
                    )
                    assertEquals("$label nps", 0.0, result.nps80CCD2Applied, eps)
                    assertEquals("$label 80C", 0.0, result.section80CApplied, eps)
                    assertTrue("$label tax non-negative", result.totalTax >= 0.0)
                    assertTrue(
                        "$label tax <= income",
                        result.totalTax <= result.grossIncome + eps,
                    )
                }
            }
        }
    }

    @Test
    fun salaryTab_alwaysAppliesSalariedDeductions_regardlessOfTaxTabToggle() {
        val base =
            salaryState(
                ctc = 2_000_000.0,
                regime = Regime.OLD,
                d80c = "50000",
            )
        val asSalaried = SalaryCalculator.calculate(CalculatorProjections.salaryInputs(base))
        base.salaried = false
        val withTaxToggleOff = SalaryCalculator.calculate(CalculatorProjections.salaryInputs(base))

        assertEquals(50_000.0, asSalaried.tax.standardDeduction, eps)
        assertEquals(50_000.0, withTaxToggleOff.tax.standardDeduction, eps)
        assertEquals(asSalaried.incomeTax, withTaxToggleOff.incomeTax, eps)
        assertEquals(asSalaried.annualInHand, withTaxToggleOff.annualInHand, eps)
        // 20L - 1.2L employer PF = 18.8L gross; -50k std -2.4k PT -1.5L 80C.
        assertEquals(1_677_600.0, withTaxToggleOff.tax.taxableIncome, eps)
    }

    @Test
    fun taxTab_withoutSalariedDeductions_keepsOldRegimeChapterVIADeductions() {
        fun stateFor(
            regime: Regime,
            salaried: Boolean,
        ): CalculatorState =
            CalculatorState(
                fy = FinancialYear.FY_2026_27,
                regime = regime,
                ageBand = AgeBand.BELOW_60,
                proTax = "2400",
                d80c = "50000",
                pfIn80c = true,
                ctc = "2000000",
                basicPercent = 50f,
                pfCapped = false,
                income = "1880000",
                salaried = salaried,
                taxBasic = "",
            )

        val oldSalaried = CalculatorProjections.taxResult(stateFor(Regime.OLD, true))
        // 18.8L - 50k std - 2.4k PT - 1.5L 80C (50k manual + 1.2L PF capped).
        assertEquals(50_000.0, oldSalaried.standardDeduction, eps)
        assertEquals(150_000.0, oldSalaried.section80CApplied, eps)
        assertEquals(1_677_600.0, oldSalaried.taxableIncome, eps)

        // Non-salaried: auto employee PF is excluded (#207), manual 80C still applies.
        val oldNotSalaried = CalculatorProjections.taxResult(stateFor(Regime.OLD, false))
        assertEquals(0.0, oldNotSalaried.standardDeduction, eps)
        assertEquals(50_000.0, oldNotSalaried.section80CApplied, eps)
        assertEquals(50_000.0, oldNotSalaried.totalDeductions, eps)
        assertEquals(1_830_000.0, oldNotSalaried.taxableIncome, eps)
        assertTrue(oldNotSalaried.totalTax >= oldSalaried.totalTax)

        val newSalaried = CalculatorProjections.taxResult(stateFor(Regime.NEW, true))
        assertEquals(75_000.0, newSalaried.standardDeduction, eps)
        assertEquals(0.0, newSalaried.section80CApplied, eps)
        assertEquals(77_400.0, newSalaried.totalDeductions, eps)
        assertEquals(1_802_600.0, newSalaried.taxableIncome, eps)

        val newNotSalaried = CalculatorProjections.taxResult(stateFor(Regime.NEW, false))
        assertEquals(0.0, newNotSalaried.standardDeduction, eps)
        assertEquals(0.0, newNotSalaried.totalDeductions, eps)
        assertEquals(1_880_000.0, newNotSalaried.taxableIncome, eps)
        assertTrue(newNotSalaried.totalTax >= newSalaried.totalTax)
    }
}
