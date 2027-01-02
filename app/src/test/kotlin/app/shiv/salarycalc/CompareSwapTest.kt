// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.shiv.salarycalc.logic.OfferComparer
import app.shiv.salarycalc.model.OfferProfile
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.ui.formatAmountInput
import app.shiv.salarycalc.ui.state.OfferProfileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Offer A/B swap on Compare (#230): saved-instance-backed, reversible, in-memory only. */
class CompareSwapTest : ComposeUiTestBase() {
    @Test
    fun swapExchangesAllFieldsAndIsReversible() {
        val a =
            OfferProfileState(
                ctc = "1200000",
                basicPercent = 50f,
                regime = Regime.NEW,
                metro = true,
                employerNps = "50000",
                d80c = "100000",
                d80d = "25000",
                dNps1b = "50000",
                dHome = "150000",
                dHra = "180000",
                dOther = "10000",
            )
        val b =
            OfferProfileState(
                ctc = "1800000",
                basicPercent = 40f,
                regime = Regime.OLD,
                metro = false,
                employerNps = "20000",
                d80c = "150000",
                d80d = "50000",
                dNps1b = "25000",
                dHome = "200000",
                dHra = "90000",
                dOther = "5000",
            )
        val saver = OfferProfileState.saver()

        fun snapshot(s: OfferProfileState): Any? = with(saver) { SaverScope { true }.save(s) }
        val before = listOf(snapshot(a), snapshot(b))

        a.swapWith(b)
        assertEquals(before[1], snapshot(a))
        assertEquals(before[0], snapshot(b))

        a.swapWith(b)
        assertEquals(before[0], snapshot(a))
        assertEquals(before[1], snapshot(b))
    }

    @Test
    fun swapFlipsComparisonDifferences() {
        val assumptions = SalaryAssumptions()
        val a = OfferProfile(annualCtc = 1_200_000.0, basicPercentOfCtc = 0.5)
        val b = OfferProfile(annualCtc = 1_800_000.0, basicPercentOfCtc = 0.5)
        val forward = OfferComparer.compare(a, b, assumptions)
        val swapped = OfferComparer.compare(b, a, assumptions)
        assertEquals(-forward.annualInHandDifference, swapped.annualInHandDifference, 0.01)
        assertEquals(-forward.monthlyInHandDifference, swapped.monthlyInHandDifference, 0.01)
        assertEquals(-forward.annualTaxDifference, swapped.annualTaxDifference, 0.01)
        assertTrue(forward.annualInHandDifference > 0)
    }

    @Test
    fun swapButtonExchangesAndRestoresEnteredOffers() {
        openTab("Compare")
        val ctcLabel = composeRule.activity.getString(R.string.salary_ctc_label)
        amountField(ctcLabel, 0).performTextInput("1200000")
        amountField(ctcLabel, 1).performTextInput("1800000")
        composeRule.waitForIdle()

        val swapButton =
            composeRule.onNodeWithText(composeRule.activity.getString(R.string.compare_swap_button))
        swapButton.performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(formatAmountInput("1800000"), displayedAmount(ctcLabel, 0))
        assertEquals(formatAmountInput("1200000"), displayedAmount(ctcLabel, 1))
        composeRule
            .onNodeWithText(
                composeRule.activity.getString(R.string.compare_row_annual_diff),
            ).performScrollTo()
            .assertExists()

        swapButton.performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(formatAmountInput("1200000"), displayedAmount(ctcLabel, 0))
        assertEquals(formatAmountInput("1800000"), displayedAmount(ctcLabel, 1))
    }
}
