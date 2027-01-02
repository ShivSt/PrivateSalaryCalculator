// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Captures and verifies the floating navigation bar against the oinkoin-style design (#274):
 * circular translucent highlight, no rectangular backdrop, visible glide, compact fold.
 * Captures are written to `app/build/captures/` for visual comparison.
 */
class FloatingNavBarCaptureTest : ComposeUiTestBase() {
    @Before
    fun enableFloatingBar() {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText("Floating").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFlatBackToMoreHome()
        openTab("Salary")
    }

    @Test
    fun floatingBarHasCircularHighlightAndNoBackingBox() {
        composeRule.waitForIdle()
        val density = composeRule.density.density
        val bar = composeRule.onNodeWithTag("floating_nav_bar").fetchSemanticsNode().boundsInRoot
        val pill = composeRule.onNodeWithTag("floating_nav_pill").fetchSemanticsNode().boundsInRoot

        assertEquals("Highlight must be circular", pill.width, pill.height, 2f)
        assertEquals("Expanded highlight should enclose the whole tab (64dp)", 64f * density, pill.width, 2f)
        assertEquals("Bar should be 72dp expanded", 72f * density, bar.height, 2f)
        assertEquals("Highlight should center on the first tab", bar.left + bar.width / 8f, pill.center.x, 4f)

        captureScreen("floating_nav_expanded")
        captureTag("floating_nav_bar", "floating_nav_expanded_crop")
    }

    @Test
    fun floatingHighlightGlidesBetweenTabsAndFoldsOnScroll() {
        composeRule.waitForIdle()
        val bar = composeRule.onNodeWithTag("floating_nav_bar").fetchSemanticsNode().boundsInRoot
        val tab0Center = bar.left + bar.width / 8f
        val tab1Center = bar.left + bar.width * 3f / 8f

        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.onNode(hasRole(Role.Tab) and hasText("Income Tax")).performClick()
            composeRule.mainClock.advanceTimeBy(120)
            composeRule.mainClock.advanceTimeByFrame()
            val midPill = composeRule.onNodeWithTag("floating_nav_pill").fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Highlight should glide between the first and second tab (x=${midPill.center.x})",
                midPill.center.x > tab0Center + 4f && midPill.center.x < tab1Center - 4f,
            )
            captureScreen("floating_nav_mid_glide")
        } finally {
            composeRule.mainClock.autoAdvance = true
        }

        composeRule.waitForIdle()
        val settledPill = composeRule.onNodeWithTag("floating_nav_pill").fetchSemanticsNode().boundsInRoot
        assertEquals("Highlight should settle on the second tab", tab1Center, settledPill.center.x, 4f)
        assertEquals("Highlight must stay circular", settledPill.width, settledPill.height, 2f)
        captureScreen("floating_nav_income_tax")

        composeRule
            .onRoot()
            .performTouchInput {
                swipeUp(startY = height * 0.75f, endY = height * 0.35f)
            }
        composeRule.waitForIdle()
        val density = composeRule.density.density
        val compactBar = composeRule.onNodeWithTag("floating_nav_bar").fetchSemanticsNode().boundsInRoot
        val compactPill = composeRule.onNodeWithTag("floating_nav_pill").fetchSemanticsNode().boundsInRoot
        assertEquals("Compact bar should fold to 56dp", 56f * density, compactBar.height, 2f)
        assertEquals("Compact highlight must stay circular", compactPill.width, compactPill.height, 2f)
        assertEquals("Compact highlight should scale down to 48dp", 48f * density, compactPill.width, 2f)
        captureScreen("floating_nav_compact")
    }
}
