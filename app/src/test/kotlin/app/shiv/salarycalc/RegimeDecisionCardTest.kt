// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parity and caveat checks for the New vs Old regime decision card (#214). */
class RegimeDecisionCardTest : ComposeUiTestBase() {
    @Test
    fun cardMatchesBothRegimeTabResultsAndToggles() {
        val state = CalculatorState(ctc = "1200000")
        val inputs = CalculatorProjections.salaryInputs(state)
        val newResult = SalaryCalculator.calculate(inputs.copy(regime = Regime.NEW))
        val oldResult = SalaryCalculator.calculate(inputs.copy(regime = Regime.OLD))

        amountField(composeRule.activity.getString(R.string.salary_ctc_label)).performTextInput("1200000")
        composeRule.waitForIdle()

        assertCardContains(
            composeRule.activity.getString(R.string.salary_regime_decision_caveat),
        )
        scrollAboveCapsuleAndClick(
            composeRule.activity.getString(R.string.salary_regime_decision_expand),
        )

        for (result in listOf(newResult, oldResult)) {
            assertCardContains(formatInr(result.annualInHand))
            assertCardContains(formatInr(result.monthlyInHand))
            assertCardContains(formatInr(result.incomeTax))
        }
        assertCardContains(
            formatInr(kotlin.math.abs(newResult.annualInHand - oldResult.annualInHand)),
        )
        assertCardContains(
            composeRule.activity.getString(R.string.salary_regime_decision_diff_in_hand),
        )
        assertCardContains(
            composeRule.activity.getString(R.string.salary_regime_decision_diff_tax),
        )

        scrollAboveCapsuleAndClick(
            composeRule.activity.getString(R.string.salary_regime_decision_collapse),
        )
        assertCardContains(
            composeRule.activity.getString(R.string.salary_regime_decision_expand),
        )
    }

    private fun scrollAboveCapsuleAndClick(text: String) {
        val node = composeRule.onNodeWithText(text)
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

    private fun assertCardContains(text: String) {
        val card = composeRule.onNodeWithTag("regime_decision_card").fetchSemanticsNode()
        val texts = mutableListOf<String>()

        fun visit(node: SemanticsNode) {
            node.config
                .getOrNull(SemanticsProperties.Text)
                ?.forEach { texts += it.text }
            node.children.forEach(::visit)
        }
        visit(card)
        assertTrue("Regime decision card is missing '$text'; found $texts", texts.contains(text))
    }
}
