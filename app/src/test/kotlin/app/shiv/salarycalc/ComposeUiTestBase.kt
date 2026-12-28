// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import app.shiv.salarycalc.ui.feature.settings.SettingsRoute
import app.shiv.salarycalc.ui.formatAmountInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Shared Robolectric/Compose fixture and page-agnostic UI behavior assertions (#261, #262).
 *
 * Feature/page test classes inherit this fixture and call these primitives with their own
 * parameterized data sets; this base contains no page-specific data tables or tests.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric 4.18.1 (latest stable) has no API 37 runtime here, so the UI tests stay
// on API 35 until the upgrade tracked in #154. The app itself targets 37.
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
abstract class ComposeUiTestBase {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    fun openTab(tab: String) {
        composeRule.onNodeWithText(tab).performClick()
        composeRule.waitForIdle()
    }

    fun openSettingsHome() {
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_row_APPEARANCE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    fun openSettingsRow(route: SettingsRoute) {
        composeRule.onNodeWithTag("settings_row_${route.name}").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Shared #243 flat-Back assertion: Back from any sub-page returns to Settings home. */
    fun assertFlatBackToSettingsHome() {
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_row_APPEARANCE").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isEmpty()
        }
    }

    fun closeSettingsWithSystemBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("Open settings").fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Every clickable control without visible text needs a content description for TalkBack (#208). */
    fun assertControlsHaveContentDescriptions(screen: String) {
        composeRule.waitForIdle()
        val missing = mutableListOf<String>()

        fun visit(node: SemanticsNode) {
            val clickable = node.config.contains(SemanticsActions.OnClick)
            val text =
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    .orEmpty()
                    .joinToString(" ")
                    .trim()
            val description =
                node.config
                    .getOrNull(SemanticsProperties.ContentDescription)
                    .orEmpty()
                    .joinToString(" ")
                    .trim()
            if (clickable && text.isEmpty() && description.isEmpty()) {
                missing += "node=${node.id}, role=${node.config.getOrNull(SemanticsProperties.Role)}"
            }
            node.children.forEach(::visit)
        }
        visit(composeRule.onRoot().fetchSemanticsNode())
        assertTrue(
            "$screen has clickable controls without visible text or contentDescription: $missing",
            missing.isEmpty(),
        )
    }

    /**
     * Mid-transition check (#258): the incoming collapsing title and body content must share
     * the same horizontal slide offset, rather than the title snapping into place.
     */
    fun assertCohesiveSlide(
        title: String,
        bodyMarker: String,
        openPage: () -> Unit,
    ) {
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        try {
            openPage()
            composeRule.mainClock.advanceTimeBy(120)
            composeRule.mainClock.advanceTimeByFrame()

            // Target the incoming collapsing top-bar title, not the outgoing home row that
            // still carries the same label during the transition.
            val titleLeft =
                composeRule
                    .onAllNodes(hasTestTag("collapsing_title") and hasText(title))
                    .fetchSemanticsNodes()
                    .single()
                    .boundsInRoot
                    .left
            val bodyLeft =
                composeRule
                    .onNodeWithText(bodyMarker)
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .left
            assertTrue("$title: body should be sliding in from the right, left=$bodyLeft", bodyLeft > 100f)
            assertTrue(
                "$title: title and body should slide together as one unit (title=$titleLeft, body=$bodyLeft)",
                abs(titleLeft - bodyLeft) <= 60f,
            )
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    /** [occurrence] disambiguates identically labelled fields such as Offer A / Offer B. */
    fun amountField(
        label: String,
        occurrence: Int = 0,
    ): SemanticsNodeInteraction {
        if (occurrence == 0) {
            return composeRule
                .onNode(hasSetTextAction() and hasText(label))
                .performScrollTo()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasSetTextAction() and hasText(label)).fetchSemanticsNodes().size > occurrence
        }
        return composeRule
            .onAllNodes(hasSetTextAction() and hasText(label))[occurrence]
            .performScrollTo()
    }

    /** Shared #242 regression assertion: grouped amounts stay editable one digit at a time. */
    fun assertGroupedAmountBackspace(
        label: String,
        typed: String,
        expectedAfterBackspaces: List<String>,
        occurrence: Int = 0,
    ) {
        val field = amountField(label, occurrence)
        if (displayedAmount(label, occurrence).isNotEmpty()) {
            field.performTextClearance()
            composeRule.waitForIdle()
        }
        field.performTextInput(typed)
        composeRule.waitForIdle()
        assertEquals("$label: grouped amount after input", formatAmountInput(typed), displayedAmount(label, occurrence))
        for (expected in expectedAfterBackspaces) {
            field.performKeyInput { pressKey(Key.Backspace) }
            composeRule.waitForIdle()
            assertEquals("$label: Backspace should remove exactly one digit", expected, displayedAmount(label, occurrence))
        }
    }

    fun displayedAmount(
        label: String,
        occurrence: Int = 0,
    ): String =
        amountField(label, occurrence)
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.EditableText)
            ?.text
            .orEmpty()
}
