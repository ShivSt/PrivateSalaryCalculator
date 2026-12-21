package app.shiv.salarycalc

import app.shiv.salarycalc.logic.OfferComparer
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.OfferProfile
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.state.OfferProfileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfferComparerTest {

    private val eps = 0.01

    @Test
    fun compare_evaluatesEachOfferAndReportsBDifferences() {
        val a = OfferProfile(
            annualCtc = 1_200_000.0,
            basicPercentOfCtc = 0.5,
            regime = Regime.NEW,
            metro = true
        )
        val b = OfferProfile(
            annualCtc = 1_800_000.0,
            basicPercentOfCtc = 0.4,
            regime = Regime.OLD,
            metro = false,
            deductions = TaxDeductions(section80C = 100_000.0, section80D = 25_000.0)
        )
        val comparison = OfferComparer.compare(a, b, SalaryAssumptions())
        val expectedA = SalaryCalculator.calculate(a.toSalaryInputs(SalaryAssumptions()))
        val expectedB = SalaryCalculator.calculate(b.toSalaryInputs(SalaryAssumptions()))

        assertEquals(expectedA.annualInHand, comparison.offerA.result.annualInHand, eps)
        assertEquals(expectedB.annualInHand, comparison.offerB.result.annualInHand, eps)
        assertEquals(expectedB.incomeTax, comparison.offerB.result.incomeTax, eps)
        assertEquals(expectedB.annualInHand - expectedA.annualInHand, comparison.annualInHandDifference, eps)
        assertEquals(expectedB.monthlyInHand - expectedA.monthlyInHand, comparison.monthlyInHandDifference, eps)
        assertEquals(expectedB.incomeTax - expectedA.incomeTax, comparison.annualTaxDifference, eps)
    }

    @Test
    fun identicalOffers_haveZeroDifference() {
        val a = OfferProfile(
            annualCtc = 1_500_000.0,
            regime = Regime.OLD,
            basicPercentOfCtc = 0.45,
            metro = false
        )
        val comparison = OfferComparer.compare(a, a, SalaryAssumptions())
        assertEquals(0.0, comparison.annualInHandDifference, eps)
        assertEquals(0.0, comparison.monthlyInHandDifference, eps)
        assertEquals(0.0, comparison.annualTaxDifference, eps)
    }

    @Test
    fun compare_matchesSalaryTabForIdenticalInputs_acrossIncomeMatrixRegimesAndAssumptions() {
        val matrix = listOf(
            150_000.0, 250_000.0, 500_000.0, 800_000.0, 1_250_000.0, 1_500_000.0,
            1_800_000.0, 2_000_000.0, 2_500_000.0, 3_000_000.0, 3_500_000.0,
            4_000_000.0, 5_000_000.0, 6_000_000.0, 7_000_000.0, 8_000_000.0,
            10_000_000.0
        )
        // One entry per interesting combination of the Salary-tab settings Compare
        // inherits (#103, #105): FY, PF cap, gratuity, professional tax, age band and
        // PF-in-80C.
        val assumptionSets = listOf(
            SalaryAssumptions(),
            SalaryAssumptions(
                financialYear = FinancialYear.FY_2025_26,
                pfCappedAt15k = true,
                includeGratuity = true,
                professionalTaxAnnual = 2500.0,
                includeEmployeePfIn80C = false
            ),
            SalaryAssumptions(
                pfCappedAt15k = true,
                professionalTaxAnnual = 0.0,
                ageBand = AgeBand.SENIOR_60_80
            ),
            SalaryAssumptions(
                financialYear = FinancialYear.FY_2025_26,
                includeGratuity = true,
                professionalTaxAnnual = 1200.0,
                ageBand = AgeBand.SUPER_SENIOR_80_PLUS,
                includeEmployeePfIn80C = false
            ),
            SalaryAssumptions(
                pfCappedAt15k = true,
                includeGratuity = true,
                ageBand = AgeBand.SUPER_SENIOR_80_PLUS
            )
        )
        for (assumptions in assumptionSets) {
            for (ctc in matrix) {
                for (regime in Regime.entries) {
                    for (metro in listOf(true, false)) {
                        val label = "ctc=$ctc regime=$regime metro=$metro $assumptions"
                        // 80D is deliberately above the below-60 cap so the age-band cap
                        // is exercised; both tabs must clamp it identically.
                        val profile = OfferProfile(
                            annualCtc = ctc,
                            basicPercentOfCtc = 0.50,
                            regime = regime,
                            metro = metro,
                            deductions = TaxDeductions(
                                section80C = 50_000.0,
                                section80D = 50_000.0,
                                nps80CCD1B = 50_000.0,
                                homeLoanInterest = 200_000.0,
                                hraExemption = 20_000.0,
                                otherDeductions = 10_000.0
                            )
                        )
                        val compared = OfferComparer.evaluate(profile, assumptions).result
                        val state = CalculatorState(
                            fy = assumptions.financialYear,
                            regime = regime,
                            ageBand = assumptions.ageBand,
                            proTax = assumptions.professionalTaxAnnual.toLong().toString(),
                            d80c = "50000",
                            d80d = "50000",
                            dNps1b = "50000",
                            dHome = "200000",
                            dHra = "20000",
                            dOther = "10000",
                            pfIn80c = assumptions.includeEmployeePfIn80C,
                            ctc = ctc.toLong().toString(),
                            basicPercent = 50f,
                            metro = metro,
                            pfCapped = assumptions.pfCappedAt15k,
                            gratuity = assumptions.includeGratuity,
                            employerNps = ""
                        )
                        val salaryTab = SalaryCalculator.calculate(
                            CalculatorProjections.salaryInputs(state)
                        )

                        assertEquals("$label incomeTax", salaryTab.incomeTax, compared.incomeTax, eps)
                        assertEquals("$label annualInHand", salaryTab.annualInHand, compared.annualInHand, eps)
                        assertEquals("$label monthlyInHand", salaryTab.monthlyInHand, compared.monthlyInHand, eps)
                        assertEquals("$label totalDeductions", salaryTab.totalDeductions, compared.totalDeductions, eps)
                        assertEquals("$label professionalTax", salaryTab.professionalTax, compared.professionalTax, eps)
                        assertEquals("$label taxableIncome", salaryTab.tax.taxableIncome, compared.tax.taxableIncome, eps)
                        assertEquals("$label totalTax", salaryTab.tax.totalTax, compared.tax.totalTax, eps)
                        assertEquals(
                            "$label section80CApplied",
                            salaryTab.tax.section80CApplied,
                            compared.tax.section80CApplied,
                            eps
                        )
                        assertEquals("$label nps", 0.0, compared.nps80CCD2Applied, eps)
                    }
                }
            }
        }
    }

    @Test
    fun compare_newRegimeIgnoresOldRegimeDeductions() {
        val oldOnly = TaxDeductions(
            section80C = 100_000.0,
            section80D = 25_000.0,
            nps80CCD1B = 50_000.0,
            homeLoanInterest = 200_000.0,
            hraExemption = 100_000.0,
            otherDeductions = 10_000.0
        )
        val newClean = OfferComparer.evaluate(
            OfferProfile(annualCtc = 2_000_000.0, regime = Regime.NEW),
            SalaryAssumptions()
        ).result
        val newStale = OfferComparer.evaluate(
            OfferProfile(
                annualCtc = 2_000_000.0,
                regime = Regime.NEW,
                deductions = oldOnly
            ),
            SalaryAssumptions()
        ).result
        assertEquals(newClean.incomeTax, newStale.incomeTax, eps)
        assertEquals(newClean.annualInHand, newStale.annualInHand, eps)
        assertEquals(0.0, newStale.tax.section80CApplied, eps)

        val oldNoDeductions = OfferComparer.evaluate(
            OfferProfile(annualCtc = 2_000_000.0, regime = Regime.OLD),
            SalaryAssumptions()
        ).result
        val oldWithDeductions = OfferComparer.evaluate(
            OfferProfile(
                annualCtc = 2_000_000.0,
                regime = Regime.OLD,
                deductions = oldOnly
            ),
            SalaryAssumptions()
        ).result
        assertTrue(oldWithDeductions.incomeTax < oldNoDeductions.incomeTax)
        assertEquals(150_000.0, oldWithDeductions.tax.section80CApplied, eps)
    }

    @Test
    fun compare_employerNps_matchesSalaryTabUnderBothRegimesAndCaps() {
        for (regime in Regime.entries) {
            for (nps in listOf("0", "50000", "250000")) {
                val label = "regime=$regime nps=$nps"
                val offerState = OfferProfileState(
                    ctc = "2000000",
                    basicPercent = 50f,
                    regime = regime,
                    employerNps = nps
                )
                val compared = OfferComparer.evaluate(
                    offerState.toOfferProfile(SalaryAssumptions()),
                    SalaryAssumptions()
                ).result
                val salaryState = CalculatorState(
                    ctc = "2000000",
                    basicPercent = 50f,
                    regime = regime,
                    employerNps = nps
                )
                val salaryTab = SalaryCalculator.calculate(
                    CalculatorProjections.salaryInputs(salaryState)
                )

                assertEquals("$label employerNps", salaryTab.employerNps, compared.employerNps, eps)
                assertEquals(
                    "$label npsApplied",
                    salaryTab.nps80CCD2Applied,
                    compared.nps80CCD2Applied,
                    eps
                )
                assertEquals("$label incomeTax", salaryTab.incomeTax, compared.incomeTax, eps)
                assertEquals("$label annualInHand", salaryTab.annualInHand, compared.annualInHand, eps)
                assertEquals("$label monthlyInHand", salaryTab.monthlyInHand, compared.monthlyInHand, eps)
            }
        }
    }

    @Test
    fun compareDeductionsSection_hidesOldOnlyFieldsOnNewRegime() {
        val file = listOf(
            File("../app/src/main/kotlin/app/shiv/salarycalc/ui/sections/compare/OfferEditorSection.kt"),
            File("app/src/main/kotlin/app/shiv/salarycalc/ui/sections/compare/OfferEditorSection.kt"),
            File("src/main/kotlin/app/shiv/salarycalc/ui/sections/compare/OfferEditorSection.kt")
        ).firstOrNull { it.exists() } ?: error("OfferEditorSection.kt not found")
        val src = file.readText()
        assertTrue(src.contains("DeductionsSection("))
        assertTrue(src.contains("R.string.deductions_title"))
        assertTrue(src.contains("R.string.compare_new_regime_note"))
        assertTrue(src.contains("R.string.compare_deductions_subtitle_old"))

        // Old-regime amount fields are gated inside the shared card rather than the whole
        // card being hidden on the New Regime.
        val section = listOf(
            File("../app/src/main/kotlin/app/shiv/salarycalc/ui/components/fields/DeductionsSection.kt"),
            File("app/src/main/kotlin/app/shiv/salarycalc/ui/components/fields/DeductionsSection.kt"),
            File("src/main/kotlin/app/shiv/salarycalc/ui/components/fields/DeductionsSection.kt")
        ).firstOrNull { it.exists() } ?: error("DeductionsSection.kt not found")
        val sectionSrc = section.readText()
        assertTrue(sectionSrc.contains("AnimatedVisibility(visible = regime == Regime.OLD)"))
        assertTrue(sectionSrc.contains("AnimatedVisibility(visible = regime == Regime.NEW)"))

        val resources = listOf(
            File("../app/src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml"),
            File("src/main/res/values/strings.xml")
        ).firstOrNull { it.exists() } ?: error("strings.xml not found")
        val strings = resources.readText()
        assertTrue(
            strings.contains(
                "name=\"compare_new_regime_note\">Employer NPS 80CCD(2) above is deductible"
            )
        )
        assertTrue(
            strings.contains(
                "name=\"compare_deductions_subtitle_old\">Old-regime deductions · tap to open"
            )
        )
    }

    @Test
    fun compareScreen_showsSummaryActionsOnlyWhenBothOffersHaveCtc() {
        val file = listOf(
            File("../app/src/main/kotlin/app/shiv/salarycalc/ui/screens/CompareScreen.kt"),
            File("app/src/main/kotlin/app/shiv/salarycalc/ui/screens/CompareScreen.kt"),
            File("src/main/kotlin/app/shiv/salarycalc/ui/screens/CompareScreen.kt")
        ).firstOrNull { it.exists() } ?: error("CompareScreen.kt not found")
        val src = file.readText()
        val gatedBlock = Regex(
            """if \(hasBothOffers\) \{(.*?)\} else \{""",
            RegexOption.DOT_MATCHES_ALL
        ).find(src)?.groupValues?.get(1) ?: error("hasBothOffers block not found")

        assertTrue(gatedBlock.contains("CompareResultsSection(comparison)"))
        assertTrue(gatedBlock.contains("SummaryActions(summary = summary)"))
        assertTrue(gatedBlock.contains("R.string.compare_share_summary_title"))
        assertTrue(src.contains("buildCompareSummary(context, comparison)"))
        // Reuse the shared privacy-preserving actions rather than duplicating clipboard/share code.
        assertFalse(src.contains("ClipboardManager"))
        assertFalse(src.contains("ACTION_SEND"))
    }

    @Test
    fun compareScreen_inheritsSalaryTabAssumptionsAndShowsThem() {
        val file = listOf(
            File("../app/src/main/kotlin/app/shiv/salarycalc/ui/screens/CompareScreen.kt"),
            File("app/src/main/kotlin/app/shiv/salarycalc/ui/screens/CompareScreen.kt"),
            File("src/main/kotlin/app/shiv/salarycalc/ui/screens/CompareScreen.kt")
        ).firstOrNull { it.exists() } ?: error("CompareScreen.kt not found")
        val src = file.readText()
        assertTrue(src.contains("CalculatorProjections.salaryAssumptions(calculatorState)"))
        assertTrue(src.contains("CompareAssumptionsSection(assumptions)"))
        assertTrue(src.contains("remember(profileA, profileB, assumptions)"))
        assertFalse("Compare must not fall back to the latest FY", src.contains("FinancialYear.latest"))
        assertFalse("Compare must not hardcode the age band", src.contains("AgeBand.BELOW_60"))
        assertFalse("Compare must not hardcode PF-in-80C", src.contains("includeEmployeePf = true"))

        val offerFile = listOf(
            File("../app/src/main/kotlin/app/shiv/salarycalc/ui/sections/compare/OfferEditorSection.kt"),
            File("app/src/main/kotlin/app/shiv/salarycalc/ui/sections/compare/OfferEditorSection.kt"),
            File("src/main/kotlin/app/shiv/salarycalc/ui/sections/compare/OfferEditorSection.kt")
        ).firstOrNull { it.exists() } ?: error("OfferEditorSection.kt not found")
        val offerSrc = offerFile.readText()
        assertTrue(offerSrc.contains("pfCappedAt15k = assumptions.pfCappedAt15k"))
        assertTrue(offerSrc.contains("includeEmployeePf = assumptions.includeEmployeePfIn80C"))
        assertTrue(offerSrc.contains("InputLimits.section80DCap(assumptions.ageBand, fy)"))
        assertFalse(offerSrc.contains("FinancialYear.latest"))
        assertFalse(offerSrc.contains("AgeBand.BELOW_60"))
        assertFalse(offerSrc.contains("includeEmployeePf = true"))

        val resources = listOf(
            File("../app/src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml"),
            File("src/main/res/values/strings.xml")
        ).firstOrNull { it.exists() } ?: error("strings.xml not found")
        val strings = resources.readText()
        assertTrue(strings.contains("name=\"compare_assumptions_subtitle\""))
        assertTrue(strings.contains("Referenced from the top bar and Salary tab"))
        assertTrue(strings.contains("name=\"compare_assumptions_note\""))
    }
}
