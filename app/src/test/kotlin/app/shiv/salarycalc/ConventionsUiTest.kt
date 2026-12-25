// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Behavioral checks for the UI and architecture conventions reviewed in CONTRIBUTING.md (#208).
 * These run on the JVM with Robolectric alongside ComposeSmokeTest, without asserting source wording.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class ConventionsUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterCtc(amount: String) {
        composeRule
            .onNodeWithText("Annual CTC (Cost to Company)")
            .performScrollTo()
            .performTextInput(amount)
        composeRule.waitForIdle()
    }

    private fun selectTab(tab: String) {
        composeRule.onNodeWithText(tab).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun bottomTabsAndSettingsOverlay_navigateAndHideBottomBarWhileOpen() {
        for (tab in listOf("Salary", "Income Tax", "Compare")) {
            composeRule.onNodeWithText(tab).assertIsDisplayed()
        }
        composeRule.onNodeWithText("Salary").assertIsSelected()

        selectTab("Income Tax")
        composeRule
            .onNodeWithText("Enter your annual income to see the tax for the selected regime.")
            .assertExists()

        selectTab("Compare")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Annual CTC (Cost to Company)").fetchSemanticsNodes().size == 2
        }

        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        for (tab in listOf("Salary", "Income Tax", "Compare")) {
            composeRule.onNodeWithText(tab).assertDoesNotExist()
        }

        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Compare").assertIsSelected()
    }

    @Test
    fun switchingTabs_preservesTabInputsAndTheSharedFinancialYear() {
        composeRule.onNodeWithContentDescription("Financial year, FY 2026-27").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FY 2025-26 (AY 2026-27)").performClick()
        composeRule.waitForIdle()
        enterCtc("1200000")

        selectTab("Income Tax")
        composeRule.onNodeWithContentDescription("Financial year, FY 2025-26").assertExists()
        selectTab("Salary")
        composeRule.onNodeWithContentDescription("Financial year, FY 2025-26").assertExists()
        composeRule.onNodeWithText("12,00,000").assertExists()

        selectTab("Compare")
        composeRule.onNodeWithContentDescription("Financial year, FY 2025-26").assertExists()
    }

    @Test
    fun newRegimeHidesOldOnlyDeductionFields() {
        enterCtc("1200000")
        val oldOnlyLabel = composeRule.activity.getString(R.string.label_80c_excluding_pf)

        composeRule
            .onNodeWithText("Old Regime")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText(oldOnlyLabel)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Include employee PF in 80C").assertExists()

        composeRule
            .onNodeWithText("New Regime")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(oldOnlyLabel).assertDoesNotExist()
        composeRule.onNodeWithText("Include employee PF in 80C").assertDoesNotExist()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.tax_new_regime_note)).assertExists()
    }

    @Test
    fun hiddenOldRegimeValues_areNeverPassedToNewRegimeCalculations() {
        val withOldDeductions =
            CalculatorState(
                regime = Regime.NEW,
                ctc = "1200000",
                d80c = "150000",
                d80d = "25000",
                dNps1b = "50000",
                dHome = "200000",
                dHra = "100000",
                dOther = "50000",
            )
        val withoutOldDeductions = CalculatorState(regime = Regime.NEW, ctc = "1200000")

        val inputs = CalculatorProjections.salaryInputs(withOldDeductions)
        assertEquals(0.0, inputs.deductions.section80C, 0.0)
        assertEquals(0.0, inputs.deductions.section80D, 0.0)
        assertEquals(0.0, inputs.deductions.nps80CCD1B, 0.0)
        assertEquals(0.0, inputs.deductions.homeLoanInterest, 0.0)
        assertEquals(0.0, inputs.deductions.hraExemption, 0.0)
        assertEquals(0.0, inputs.deductions.otherDeductions, 0.0)
        assertEquals(
            SalaryCalculator.calculate(CalculatorProjections.salaryInputs(withoutOldDeductions)).tax.totalTax,
            SalaryCalculator.calculate(CalculatorProjections.salaryInputs(withOldDeductions)).tax.totalTax,
        )
    }

    /** Delivers a launcher-shortcut intent to the running activity (onNewIntent is protected). */
    private fun dispatchShortcut(tabIndex: Int) {
        val intent =
            Intent("app.shiv.salarycalc.action.OPEN_TAB")
                .putExtra("app.shiv.salarycalc.extra.TAB_INDEX", tabIndex)
        MainActivity::class.java
            .getDeclaredMethod("onNewIntent", Intent::class.java)
            .apply { isAccessible = true }
            .invoke(composeRule.activity, intent)
        composeRule.waitForIdle()
    }

    @Test
    fun shortcutIntent_warmStartSwitchesToTheRequestedTab() {
        dispatchShortcut(2)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Annual CTC (Cost to Company)").fetchSemanticsNodes().size == 2
        }

        dispatchShortcut(1)
        composeRule
            .onNodeWithText("Enter your annual income to see the tax for the selected regime.")
            .assertExists()

        dispatchShortcut(99)
        composeRule
            .onNodeWithText("Enter your annual income to see the tax for the selected regime.")
            .assertExists()
    }

    @Test
    fun settingsTaxReference_usesRatesFromTaxConfig() {
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText("Tax rates & deductions")
            .performScrollTo()
            .performClick()

        val latest = FinancialYear.latest

        fun capText(regime: Regime): String {
            val rate = formatDecimal(InputLimits.employerNpsRatePercent(regime, latest).toDouble(), 2)
            return composeRule.activity.getString(R.string.tax_ref_employer_nps_cap_value, "$rate%")
        }

        val newCap = capText(Regime.NEW)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(newCap).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Old Regime").performScrollTo().performClick()
        composeRule.waitForIdle()
        val oldCap = capText(Regime.OLD)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(oldCap).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
