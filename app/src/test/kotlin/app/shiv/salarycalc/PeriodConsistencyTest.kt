// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Annual/Monthly period switch consistency across Salary, Tax and Compare (#229). */
class PeriodConsistencyTest : ComposeUiTestBase() {
    @Test
    fun allThreeTabsOfferTheSamePeriodSwitch() {
        amountField(composeRule.activity.getString(R.string.salary_ctc_label)).performTextInput("1200000")
        composeRule.waitForIdle()
        assertToggleableToMonthly()

        openTab("Income Tax")
        amountField(composeRule.activity.getString(R.string.tax_income_label)).performTextInput("1200000")
        composeRule.waitForIdle()
        assertToggleableToMonthly()

        openTab("Compare")
        val ctcLabel = composeRule.activity.getString(R.string.salary_ctc_label)
        amountField(ctcLabel, 0).performTextInput("1200000")
        amountField(ctcLabel, 1).performTextInput("1800000")
        composeRule.waitForIdle()
        assertToggleableToMonthly()
    }

    private fun assertToggleableToMonthly() {
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_breakdown_annual))
            .performScrollTo()
            .assertIsSelected()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_breakdown_monthly))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_breakdown_monthly))
            .assertIsSelected()
    }

    @Test
    fun taxMonthlyFiguresEqualAnnualDividedByTwelve() {
        openTab("Income Tax")
        amountField(composeRule.activity.getString(R.string.tax_income_label)).performTextInput("1200000")
        composeRule.waitForIdle()

        val result = CalculatorProjections.taxResult(CalculatorState(income = "1200000"))
        assertEquals(
            formatInr(result.monthlyTax),
            formatInr(result.totalTax / 12.0),
        )
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_breakdown_monthly))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(formatInr(result.monthlyTax)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun compareMonthlyFiguresAppearAlongsideAnnual() {
        openTab("Compare")
        val ctcLabel = composeRule.activity.getString(R.string.salary_ctc_label)
        amountField(ctcLabel, 0).performTextInput("1200000")
        amountField(ctcLabel, 1).performTextInput("1800000")
        composeRule.waitForIdle()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.compare_row_a_monthly))
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.compare_row_b_monthly))
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.compare_row_monthly_tax_diff))
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_breakdown_monthly))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.compare_row_a_monthly_tax))
            .performScrollTo()
            .assertExists()
    }
}
