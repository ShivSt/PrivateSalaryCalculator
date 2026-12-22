// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextRange
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.formatAmountInput
import app.shiv.salarycalc.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Compose UI smoke tests for issue #33, run on the JVM with Robolectric:
 *  - entering a CTC shows the take-home result,
 *  - switching the tax regime updates the tax result,
 *  - changing the theme in Settings applies and persists the preference.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric 4.18.1 (latest stable) has no API 37 runtime here, so the UI tests stay
// on API 35 until the upgrade tracked in #154. The app itself targets 37.
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class ComposeSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterCtc(amount: String) {
        composeRule
            .onNode(hasSetTextAction() and hasText("Annual CTC (Cost to Company)"))
            .performScrollTo()
            .performTextInput(amount)
        composeRule.waitForIdle()
    }

    private fun textContaining(fragment: String): String {
        val nodes =
            composeRule
                .onAllNodesWithText(fragment, substring = true)
                .fetchSemanticsNodes()
        assertEquals("expected one node containing '$fragment'", 1, nodes.size)
        return nodes
            .single()
            .config
            .getOrNull(SemanticsProperties.Text)
            .orEmpty()
            .joinToString(" ") { it.text }
    }

    @Test
    fun enteringCtc_showsTakeHomeResult() {
        composeRule
            .onNodeWithText("Enter your annual CTC to see the full breakdown.")
            .assertExists()

        enterCtc("1200000")

        composeRule
            .onNodeWithText("MONTHLY TAKE-HOME")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("ANNUAL IN-HAND").assertExists()
        composeRule
            .onNodeWithText("Enter your annual CTC to see the full breakdown.")
            .assertDoesNotExist()
    }

    @Test
    fun typingAmountDigitsOneByOne_keepsCaretAtEndAndShowsGrouping() {
        val raw = "1234567"
        val field =
            composeRule.onNode(
                hasSetTextAction() and hasText("Annual CTC (Cost to Company)"),
            )
        for ((index, digit) in raw.withIndex()) {
            field.performTextInput(digit.toString())
            composeRule.waitForIdle()
            val prefix = raw.substring(0, index + 1)
            val config = field.fetchSemanticsNode().config
            assertEquals(
                formatAmountInput(prefix),
                config.getOrNull(SemanticsProperties.EditableText)?.text,
            )
            assertEquals(
                "caret should stay at the end after ${prefix.length} digits",
                TextRange(prefix.length),
                config.getOrNull(SemanticsProperties.TextSelectionRange),
            )
        }
    }

    @Test
    fun pastingGroupedAmount_sanitizesAndKeepsCaretAtEnd() {
        val field =
            composeRule.onNode(
                hasSetTextAction() and hasText("Annual CTC (Cost to Company)"),
            )
        field.performTextInput("12,34,567")
        composeRule.waitForIdle()
        val config = field.fetchSemanticsNode().config
        assertEquals(
            "12,34,567",
            config.getOrNull(SemanticsProperties.EditableText)?.text,
        )
        assertEquals(
            "pasted commas should be dropped from the raw value before the caret",
            TextRange(7),
            config.getOrNull(SemanticsProperties.TextSelectionRange),
        )
    }

    @Test
    fun switchingRegime_updatesTheTaxResult() {
        enterCtc("1200000")
        composeRule.onNode(hasText("New Regime") and isSelected()).assertExists()
        composeRule.onNodeWithText("New Regime (selected)").assertExists()
        val newRegimeNote = textContaining("Income tax under the")
        assertTrue(newRegimeNote.contains("New Regime"))

        composeRule
            .onNodeWithText("Old Regime")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodes(hasText("Old Regime") and isSelected())
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        val oldRegimeNote = textContaining("Income tax under the")
        assertTrue(oldRegimeNote.contains("Old Regime"))
        assertNotEquals(
            "switching regime should recompute the tax result",
            newRegimeNote,
            oldRegimeNote,
        )
        composeRule.onNodeWithText("Old Regime (selected)").assertExists()
        composeRule.onNodeWithText("New Regime (comparison)").assertExists()
        composeRule.onNodeWithText("Include employee PF in 80C").assertExists()
    }

    @Test
    fun changingThemeInSettings_appliesAndPersistsThePreference() {
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitForIdle()

        composeRule
            .onNodeWithText("Appearance")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Dark").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule
            .onNodeWithText("Dark")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Dark").assertIsSelected()
        assertEquals(
            ThemeMode.DARK,
            SettingsStore(composeRule.activity).themeMode,
        )
    }

    @Test
    fun compareTab_showsCopyAndShareSummaryOnceBothOffersHaveCtc() {
        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Copy").assertDoesNotExist()

        val ctcFields =
            composeRule.onAllNodes(
                hasSetTextAction() and hasText("Annual CTC (Cost to Company)"),
            )
        composeRule.waitUntil(timeoutMillis = 5_000) {
            ctcFields.fetchSemanticsNodes().size == 2
        }
        ctcFields[0].performScrollTo().performTextInput("1200000")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Copy").assertDoesNotExist()

        ctcFields[1].performScrollTo().performTextInput("1800000")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Share comparison").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Copy").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Share").performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithText(
                composeRule.activity.getString(R.string.summary_privacy_note),
            ).assertExists()
    }

    @Test
    fun togglingHapticFeedbackInSettings_persistsAndUpdatesSwitch() {
        val store = SettingsStore(composeRule.activity)
        assertTrue("haptics should default to on", store.hapticFeedback)

        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText("Appearance")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("haptic_feedback_switch")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule
            .onNodeWithTag("haptic_feedback_switch")
            .performScrollTo()
            .assertIsOn()

        composeRule.onNodeWithTag("haptic_feedback_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("haptic_feedback_switch").assertIsOff()
        assertFalse(store.hapticFeedback)

        composeRule.onNodeWithTag("haptic_feedback_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("haptic_feedback_switch").assertIsOn()
        assertTrue(store.hapticFeedback)
    }

    @Test
    fun topBarFinancialYearChip_switchesTheSharedYear() {
        composeRule.onNodeWithContentDescription("Financial year, FY 2026-27").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FY 2025-26 (AY 2026-27)").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Financial year, FY 2025-26").assertExists()
    }

    @Test
    fun topBar_leavesCompactSpaceAboveTheFirstCard() {
        // Regression for #122: the expanded title bar used to be 152dp tall, which pushed
        // the first card's title down to ~190dp. It should now sit well above that.
        val density = composeRule.density.density
        val cardTitleTopDp =
            composeRule
                .onNodeWithText("Your CTC")
                .fetchSemanticsNode()
                .boundsInRoot
                .top / density
        assertTrue("first card starts too low: $cardTitleTopDp dp", cardTitleTopDp <= 160f)
    }

    @Test
    fun taxTab_withEmptyCtc_rendersWithoutCrashing() {
        // Regression: in the Old regime, the PF-in-80C supporting text used %2$s with a
        // single argument, so Resources.getString threw MissingFormatArgumentException
        // while the CTC (and therefore employee PF) was empty.
        composeRule.onNodeWithText("Income Tax").performClick()
        composeRule.waitForIdle()

        composeRule
            .onNodeWithText("Enter your annual income to see the tax for the selected regime.")
            .assertExists()
        composeRule.onNodeWithText("Old Regime").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule
            .onNodeWithText("Uses employee PF from the Salary tab CTC", substring = true)
            .assertExists()
    }

    @Test
    fun salaryReset_keepsTheSelectedFinancialYear() {
        composeRule.onNodeWithContentDescription("Financial year, FY 2026-27").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FY 2025-26 (AY 2026-27)").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Reset Salary inputs").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Financial year, FY 2025-26").assertExists()
    }
}
