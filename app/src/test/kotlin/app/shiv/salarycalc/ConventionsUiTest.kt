// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Behavioral checks for UI and architecture conventions reviewed in CONTRIBUTING.md (#208).
 * Uses the same Robolectric/Compose setup as ComposeSmokeTest and avoids source-wording assertions.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class ConventionsUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun selectTab(tab: String) {
        composeRule.onNodeWithText(tab).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun settingsOverlay_opensAsAFullPageDestination() {
        for (tab in listOf("Salary", "Income Tax", "Compare")) {
            assertTrue(
                "$tab tab should be visible",
                composeRule.onAllNodesWithText(tab).fetchSemanticsNodes().isNotEmpty(),
            )
        }
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_row_APPEARANCE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Open settings").assertDoesNotExist()

        composeRule.onNodeWithTag("settings_row_APPEARANCE").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Appearance").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    @Test
    fun switchingTabs_preservesTabInputsAndTheSharedFinancialYear() {
        composeRule.onNodeWithContentDescription("Financial year, FY 2026-27").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FY 2025-26 (AY 2026-27)").performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText("Annual CTC (Cost to Company)")
            .performScrollTo()
            .performTextInput("1200000")
        composeRule.waitForIdle()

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
        composeRule
            .onNodeWithText("Annual CTC (Cost to Company)")
            .performScrollTo()
            .performTextInput("1200000")
        composeRule.waitForIdle()
        val oldOnlyLabel = composeRule.activity.getString(R.string.label_80c_excluding_pf)

        composeRule
            .onNodeWithText("Old Regime")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(oldOnlyLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Include employee PF in 80C").assertExists()

        composeRule
            .onNodeWithText("New Regime")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(oldOnlyLabel).assertDoesNotExist()
        composeRule.onNodeWithText("Include employee PF in 80C").assertDoesNotExist()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_new_regime_note))
            .assertExists()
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

        // Projections may carry shared deduction state, but New Regime tax must ignore all
        // Old-only deductions (s.115BAC / s.202).
        assertEquals(
            SalaryCalculator.calculate(CalculatorProjections.salaryInputs(withoutOldDeductions)).tax.totalTax,
            SalaryCalculator.calculate(CalculatorProjections.salaryInputs(withOldDeductions)).tax.totalTax,
            0.0,
        )
        assertEquals(
            CalculatorProjections.taxResult(withoutOldDeductions).totalTax,
            CalculatorProjections.taxResult(withOldDeductions).totalTax,
            0.0,
        )
    }
}
