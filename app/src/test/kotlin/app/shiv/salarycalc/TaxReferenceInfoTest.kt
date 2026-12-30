// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tax reference FY diff (#241) and collapsed assumptions disclosure (#215). */
class TaxReferenceInfoTest : ComposeUiTestBase() {
    @Test
    fun assumptionsCardIsCollapsedByDefault_andExpandsWithTaxDataValues() {
        openMoreTab()
        openMoreEntry(MoreRoute.TAX_REFERENCE)

        val assumptions = composeRule.onNodeWithTag("tax_ref_assumptions").performScrollTo()
        assertTrue(
            "Assumptions card should expose heading semantics",
            assumptions.fetchSemanticsNode().config.contains(SemanticsProperties.Heading),
        )
        val salaryCfg = TaxData.config(FinancialYear.latest).salary
        val gratuityText =
            composeRule.activity.getString(
                R.string.assumptions_gratuity,
                formatDecimal(salaryCfg.gratuityRate * 100, 2),
            )
        assertTrue(
            "Assumptions should be collapsed by default",
            composeRule.onAllNodesWithText(gratuityText).fetchSemanticsNodes().isEmpty(),
        )

        assumptions.performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(gratuityText).performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithText(
                composeRule.activity.getString(
                    R.string.assumptions_pro_tax,
                    formatInr(salaryCfg.professionalTaxDefault),
                    formatInr(salaryCfg.professionalTaxMax),
                ),
            ).performScrollTo()
            .assertIsDisplayed()
        assertFlatBackToMoreHome()
    }

    @Test
    fun fyDiffShowsNoChangesForLatest_andHidesWhenNoPreviousFy() {
        openMoreTab()
        openMoreEntry(MoreRoute.TAX_REFERENCE)
        composeRule.onNodeWithTag("tax_ref_diff").performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.tax_ref_diff_none))
            .performScrollTo()
            .assertIsDisplayed()

        val currentFyOption =
            composeRule.activity.getString(
                R.string.fy_option,
                FinancialYear.latest.label,
                FinancialYear.latest.assessmentYear,
            )
        composeRule.onNodeWithText(currentFyOption).performScrollTo().performClick()
        composeRule.waitForIdle()
        val first = FinancialYear.entries.first()
        composeRule
            .onNodeWithText(
                composeRule.activity.getString(R.string.fy_option, first.label, first.assessmentYear),
            ).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("tax_ref_diff").fetchSemanticsNodes().isEmpty()
        }
        assertFlatBackToMoreHome()
    }
}
