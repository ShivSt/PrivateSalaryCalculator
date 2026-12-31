// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings is a single flat destination inside More with Appearance expanded inline (#264). */
class SettingsNavigationTest : ComposeUiTestBase() {
    @Test
    fun settingsFromMore_expandsAppearanceInline_andFlatBackReturnsToMoreHome() {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)

        composeRule.onNodeWithTag("settings_group_DISPLAY").performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.about_theme))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("haptic_feedback_switch").performScrollTo().assertIsDisplayed()
        assertTrue(
            "Appearance must be expanded inline, not behind a sub-page",
            composeRule.onAllNodesWithTag("settings_row_APPEARANCE").fetchSemanticsNodes().isEmpty(),
        )
        captureScreen("Appearance_Screen_view")

        assertFlatBackToMoreHome()
        composeRule.onNodeWithTag("more_row_SETTINGS").performScrollTo().assertIsDisplayed()
    }
}
