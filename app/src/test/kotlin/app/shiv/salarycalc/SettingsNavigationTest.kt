// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Flat Settings sub-page navigation and slide transitions (#243). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class SettingsNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun backFromAnySubPageReturnsToSettingsHome_thenBackClosesSettings() {
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_row_APPEARANCE").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("settings_row_APPEARANCE").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_row_PRIVACY").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()

        composeRule.onNodeWithTag("settings_row_PRIVACY").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_row_ABOUT").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("Open settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_row_ABOUT").assertDoesNotExist()
    }

    @Test
    fun subPageTitleAndContentSlideTogetherAsOneUnit() {
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_row_TAX_REFERENCE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Mid-transition check (#258): the top-bar title must share the body's horizontal
        // slide offset rather than snapping into place immediately.
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.onNodeWithTag("settings_row_TAX_REFERENCE").performClick()
            composeRule.mainClock.advanceTimeBy(120)
            composeRule.mainClock.advanceTimeByFrame()

            // Target the incoming collapsing top-bar title, not the outgoing home row that
            // still carries the same label during the transition.
            val titleLeft =
                composeRule
                    .onAllNodes(hasTestTag("collapsing_title") and hasText("Tax rates & deductions"))
                    .fetchSemanticsNodes()
                    .single()
                    .boundsInRoot
                    .left
            val bodyLeft =
                composeRule
                    .onNodeWithText("Income tax slabs")
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .left
            assertTrue("body should be sliding in from the right, left=$bodyLeft", bodyLeft > 100f)
            assertTrue(
                "title and body should slide together as one unit (title=$titleLeft, body=$bodyLeft)",
                kotlin.math.abs(titleLeft - bodyLeft) <= 60f,
            )
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }
}
