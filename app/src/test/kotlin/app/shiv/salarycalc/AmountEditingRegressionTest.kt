// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextRange
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Salary-page regression tests for #242: all grouped amount fields stay editable digit by digit. */
class AmountEditingRegressionTest : ComposeUiTestBase() {
    @Test
    fun backspaceAfterEnteringGroupedAmount_deletesOneDigitAtATime() {
        assertGroupedAmountBackspace(
            composeRule.activity.getString(R.string.salary_ctc_label),
            "1234567",
            listOf("1,23,456", "12,345", "1,234", "123", "12", "1", ""),
        )
    }

    @Test
    fun everySalaryAmountField_handlesGroupedBackspace() {
        // A non-zero CTC keeps the salary-derived caps (employer NPS, 80C, HRA) above 1,234.
        amountField(composeRule.activity.getString(R.string.salary_ctc_label))
            .performTextInput("600000")
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText("Old Regime")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText(composeRule.activity.getString(R.string.label_80c_excluding_pf))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.salary_assumptions_title))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText(composeRule.activity.getString(R.string.professional_tax_annual_label))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        // CTC is last: clearing it to test backspace removes the salary-derived caps.
        for (label in SalaryAmountCases.labels(composeRule.activity)) {
            assertGroupedAmountBackspace(label, "1234", listOf("123", "12", "1", ""))
        }
    }

    @Test
    fun caretCanBePlacedBetweenDigits_andInsertedDigitCanBeBackspaced() {
        val label = composeRule.activity.getString(R.string.salary_ctc_label)
        val field = amountField(label)
        field.performTextInput("1234567")
        composeRule.waitForIdle()
        assertEquals("12,34,567", displayedAmount(label))

        // Selection offsets address the ungrouped text; insert after the third digit.
        field.performTextInputSelection(TextRange(3))
        field.performTextInput("9")
        composeRule.waitForIdle()
        assertEquals("1,23,94,567", displayedAmount(label))

        field.performKeyInput { pressKey(Key.Backspace) }
        composeRule.waitForIdle()
        assertEquals("12,34,567", displayedAmount(label))
    }

    @Test
    fun pastedGroupedAmount_thenBackspace_removesOneDigit() {
        val label = composeRule.activity.getString(R.string.salary_ctc_label)
        val field = amountField(label)
        field.performTextInput("12,34,567")
        composeRule.waitForIdle()
        assertEquals("12,34,567", displayedAmount(label))

        field.performKeyInput { pressKey(Key.Backspace) }
        composeRule.waitForIdle()
        assertEquals("1,23,456", displayedAmount(label))
    }
}

/** Salary-owned amount field labels, derived from the same projections as the screen. */
internal object SalaryAmountCases {
    val labelResourceNames: List<String> =
        listOf(
            "professional_tax_annual_label",
            "salary_employer_nps_label",
            "label_80c_excluding_pf",
            "label_80c_max", // alternative 80C label when employee PF is not included
            "label_80d",
            "label_nps_80ccd1b",
            "label_home_loan_interest",
            "label_hra_exemption",
            "label_other_deductions_salary",
            "salary_ctc_label",
        )

    fun labels(activity: MainActivity): List<String> {
        val state = CalculatorState(ctc = "600000", regime = Regime.OLD)
        val max80D = InputLimits.section80DCap(state.ageBand, state.fy)
        val max80CCD1B = InputLimits.section80CCD1BCap(state.fy)
        val maxHomeLoan = InputLimits.homeLoanInterestCap(state.fy)
        return listOf(
            amountString(activity, "professional_tax_annual_label"),
            amountString(activity, "salary_employer_nps_label"),
            amountString(activity, "label_80c_excluding_pf"),
            amountString(activity, "label_80d", formatInr(max80D)),
            amountString(activity, "label_nps_80ccd1b", formatInr(max80CCD1B)),
            amountString(activity, "label_home_loan_interest", formatInr(maxHomeLoan)),
            amountString(activity, "label_hra_exemption"),
            amountString(activity, "label_other_deductions_salary"),
            amountString(activity, "salary_ctc_label"),
        )
    }
}

/** Resolves a production string resource by entry name for page-owned case data. */
internal fun amountString(
    activity: MainActivity,
    name: String,
    vararg formatArgs: Any,
): String {
    val id = activity.resources.getIdentifier(name, "string", activity.packageName)
    return if (formatArgs.isEmpty()) activity.getString(id) else activity.getString(id, *formatArgs)
}
