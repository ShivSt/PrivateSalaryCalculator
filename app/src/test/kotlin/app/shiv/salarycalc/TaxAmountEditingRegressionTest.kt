// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.ui.formatInr
import org.junit.Test

/** Income Tax page regression tests for #242: every amount field stays editable digit by digit. */
class TaxAmountEditingRegressionTest : ComposeUiTestBase() {
    @Test
    fun everyIncomeTaxAmountField_handlesGroupedBackspace() {
        // Salary CTC keeps the salary-derived caps (employer NPS, 80C, HRA) above 1,234.
        amountField(amountString(composeRule.activity, "salary_ctc_label"))
            .performTextInput("600000")
        composeRule.waitForIdle()
        openTab(AccessibilityCases.tabs(composeRule.activity)[1])

        composeRule
            .onNodeWithText("Old Regime")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText(amountString(composeRule.activity, "label_80c_excluding_pf"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        // Government employer reveals the DA field (#206).
        composeRule
            .onNodeWithText("Government")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText(amountString(composeRule.activity, "tax_da_label"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        for (label in TaxAmountCases.labels(composeRule.activity)) {
            assertGroupedAmountBackspace(label, "1234", listOf("123", "12", "1", ""))
        }
    }
}

/** Income-Tax-owned amount field labels, derived from the same limits as TaxInputsSection. */
internal object TaxAmountCases {
    val labelResourceNames: List<String> =
        listOf(
            "tax_income_label",
            "professional_tax_annual_label",
            "tax_basic_label",
            "tax_da_label",
            "tax_employer_nps_label",
            "label_80c_excluding_pf",
            "label_80c_max", // alternative 80C label when employee PF is not included
            "label_80d",
            "label_nps_80ccd1b",
            "label_home_loan_interest",
            "label_hra_exemption",
            "label_other_deductions_tax",
        )

    fun labels(activity: MainActivity): List<String> {
        val fy = FinancialYear.latest
        val max80D = InputLimits.section80DCap(AgeBand.BELOW_60, fy)
        val max80CCD1B = InputLimits.section80CCD1BCap(fy)
        val maxHomeLoan = InputLimits.homeLoanInterestCap(fy)
        return listOf(
            amountString(activity, "tax_income_label"),
            amountString(activity, "professional_tax_annual_label"),
            amountString(activity, "tax_basic_label"),
            amountString(activity, "tax_da_label"),
            amountString(activity, "tax_employer_nps_label"),
            amountString(activity, "label_80c_excluding_pf"),
            amountString(activity, "label_80d", formatInr(max80D)),
            amountString(activity, "label_nps_80ccd1b", formatInr(max80CCD1B)),
            amountString(activity, "label_home_loan_interest", formatInr(maxHomeLoan)),
            amountString(activity, "label_hra_exemption"),
            amountString(activity, "label_other_deductions_tax"),
        )
    }
}
