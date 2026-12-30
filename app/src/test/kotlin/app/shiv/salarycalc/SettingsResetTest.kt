// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.shiv.salarycalc.settings.SettingsSnapshot
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Grouped settings cards and reset-all with timed Undo snackbar (#269, #262). */
internal object SettingsGroupCases {
    val tags: List<String> = listOf("DISPLAY", "NAVIGATION", "INTERACTION_PRIVACY", "RESET")
}

class SettingsResetTest : ComposeUiTestBase() {
    @Test
    fun settingsGroupsExposeSemanticHeadingsAndAllControls() {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        for (tag in SettingsGroupCases.tags) {
            val heading = composeRule.onNodeWithTag("settings_group_$tag")
            heading.performScrollTo()
            assertTrue(
                "$tag group should expose heading semantics",
                heading.fetchSemanticsNode().config.contains(SemanticsProperties.Heading),
            )
        }
        for (tag in listOf("theme_selector", "more_layout_selector", "nav_bar_style_selector", "haptic_feedback_switch", "settings_reset_row")) {
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun resetRestoresAllDefaults_andUndoSnackbarRestoresPreviousSnapshot() {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText("Dark").performScrollTo().performClick()
        composeRule.onNodeWithText("Classic").performScrollTo().performClick()
        composeRule.onNodeWithText("Cards").performScrollTo().performClick()
        composeRule.onNodeWithTag("haptic_feedback_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        val before = SettingsStore(composeRule.activity).snapshot()
        assertEquals(ThemeMode.DARK, before.themeMode)
        assertEquals(NavBarStyle.CLASSIC, before.navBarStyle)
        assertEquals(MoreLayout.CARDS, before.moreLayout)
        assertFalse(before.hapticFeedback)

        val resetRow = composeRule.onNodeWithTag("settings_reset_row").performScrollTo()
        composeRule.mainClock.autoAdvance = false
        try {
            resetRow.performClick()
            composeRule.mainClock.advanceTimeBy(120)
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals(SettingsSnapshot(), SettingsStore(composeRule.activity).snapshot())
            composeRule.onNodeWithText("System").performScrollTo().assertIsSelected()
            composeRule.onNodeWithText("Floating").performScrollTo().assertIsSelected()
            composeRule.onNodeWithText("List").performScrollTo().assertIsSelected()
            composeRule
                .onNodeWithText(composeRule.activity.getString(R.string.settings_reset_done))
                .assertIsDisplayed()

            composeRule
                .onNodeWithText(composeRule.activity.getString(R.string.settings_reset_undo))
                .performClick()
            composeRule.mainClock.advanceTimeBy(120)
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals(before, SettingsStore(composeRule.activity).snapshot())
            composeRule.onNodeWithText("Dark").performScrollTo().assertIsSelected()
            composeRule.onNodeWithText("Classic").performScrollTo().assertIsSelected()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun resetSnackbarExpiresAndKeepsDefaults() {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithTag("settings_reset_row").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText(composeRule.activity.getString(R.string.settings_reset_undo))
                .fetchSemanticsNodes()
                .isEmpty()
        }
        assertEquals(SettingsSnapshot(), SettingsStore(composeRule.activity).snapshot())
    }
}
