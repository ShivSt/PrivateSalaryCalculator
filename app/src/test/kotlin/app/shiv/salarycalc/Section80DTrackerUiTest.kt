// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Test

/** More-tab split 80D helper card: one-tap apply and Tax tab parity (#228). */
class Section80DTrackerUiTest : ComposeUiTestBase() {
    @Test
    fun split80DHelperAppliesAndMatchesTaxTabResult() {
        openMoreTab()
        openMoreEntry(MoreRoute.TRACKER_80D)
        assertControlsHaveContentDescriptions("80D tracker")

        amountField(composeRule.activity.getString(R.string.label_80d_self)).performTextInput("20000")
        val seniorLabel = composeRule.activity.getString(R.string.label_80d_parents_senior)
        scrollAboveCapsuleAndClick(composeRule.onNodeWithContentDescription(seniorLabel))
        amountField(composeRule.activity.getString(R.string.label_80d_parents)).performTextInput("50000")
        amountField(composeRule.activity.getString(R.string.label_80d_preventive)).performTextInput("4000")
        composeRule.waitForIdle()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.tracker_80d_preventive_applied))
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText(formatInr(4_000.0))
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.tracker_80d_total_row))
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText(formatInr(74_000.0))
            .performScrollTo()
            .assertExists()

        scrollAboveCapsuleAndClick(
            composeRule.onNodeWithText(composeRule.activity.getString(R.string.button_use_total_as_80d)),
        )
        assertFlatBackToMoreHome()

        openTab("Income Tax")
        scrollAboveCapsuleAndClick(
            composeRule.onNodeWithText(composeRule.activity.getString(R.string.regime_old)),
        )
        amountField(composeRule.activity.getString(R.string.tax_income_label)).performTextInput("1200000")
        composeRule.waitForIdle()

        val expected =
            CalculatorProjections.taxResult(
                CalculatorState(
                    income = "1200000",
                    regime = Regime.OLD,
                    d80dSelf = "20000",
                    d80dParents = "50000",
                    parentsSenior = true,
                    d80dPreventive = "4000",
                ),
            )
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText(formatInr(expected.totalTax))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_breakdown_annual))
            .performScrollTo()
            .assertIsSelected()
    }

    private fun scrollAboveCapsuleAndClick(node: SemanticsNodeInteraction) {
        node.performScrollTo()
        repeat(4) {
            val capsuleTop =
                composeRule
                    .onAllNodesWithTag("floating_nav_bar")
                    .fetchSemanticsNodes()
                    .firstOrNull()
                    ?.boundsInRoot
                    ?.top ?: return@repeat
            if (node.fetchSemanticsNode().boundsInRoot.bottom <= capsuleTop - 16f) return@repeat
            composeRule.onRoot().performTouchInput {
                swipeUp(startY = height * 0.7f, endY = height * 0.55f)
            }
            composeRule.waitForIdle()
        }
        node.performClick()
        composeRule.waitForIdle()
    }
}
