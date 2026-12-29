// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.ui.formatInr
import org.junit.Test

/** Compare page regression tests for #242: Offer A and Offer B amount fields stay editable. */
class CompareAmountEditingRegressionTest : ComposeUiTestBase() {
    @Test
    fun everyOfferAmountField_handlesGroupedBackspace() {
        openTab(AccessibilityCases.tabs(composeRule.activity)[2])
        val deductionsTitle = amountString(composeRule.activity, "deductions_title")
        for (offer in 0..1) {
            onNodeWithTextOccurrence("Old Regime", offer).performScrollTo().performClick()
            composeRule.waitForIdle()
            // Offer deductions start collapsed on Compare, unlike Salary and Income Tax.
            composeRule
                .onAllNodesWithText(deductionsTitle)[offer]
                .performScrollTo()
                .performClick()
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText(amountString(composeRule.activity, "label_80c_excluding_pf"))
                .fetchSemanticsNodes()
                .size == 2
        }

        val labels = CompareAmountCases.labels(composeRule.activity)
        val ctcLabel = amountString(composeRule.activity, "salary_ctc_label")
        for (offer in 0..1) {
            amountField(ctcLabel, offer).performTextInput("600000")
            composeRule.waitForIdle()
        }

        for (offer in 0..1) {
            for (label in labels) {
                assertGroupedAmountBackspace(label, "1234", listOf("123", "12", "1", ""), occurrence = offer)
            }
        }
    }

    private fun onNodeWithTextOccurrence(
        text: String,
        occurrence: Int,
    ) = composeRule.onAllNodesWithText(text)[occurrence]
}

/** Compare-owned amount field labels, derived from the same limits as OfferEditorSection. */
internal object CompareAmountCases {
    val labelResourceNames: List<String> =
        listOf(
            "salary_ctc_label",
            "salary_employer_nps_label",
            "label_80c_excluding_pf",
            "label_80d",
            "label_nps_80ccd1b",
            "label_home_loan_interest",
            "label_hra_exemption",
            "label_other_deductions_salary",
        )

    fun labels(activity: MainActivity): List<String> {
        val fy = FinancialYear.latest
        val max80D = InputLimits.section80DCap(AgeBand.BELOW_60, fy)
        val max80CCD1B = InputLimits.section80CCD1BCap(fy)
        val maxHomeLoan = InputLimits.homeLoanInterestCap(fy)
        // CTC is last: clearing it to test backspace removes this offer's salary-derived caps.
        return listOf(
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
