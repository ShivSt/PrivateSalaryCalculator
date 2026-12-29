// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.navigation.floatingContentReserve
import app.shiv.salarycalc.ui.theme.NavBarStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bottom navigation style preference, both variants and state retention (#265, #262). */
internal object NavigationBarStyleCases {
    val styles: List<NavBarStyle> = NavBarStyle.entries.toList()
}

class NavigationBarStyleTest : ComposeUiTestBase() {
    @Test
    fun navBarStyleDefaultsToFloating_andPersistsAcrossSettingsVisits() {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText("Floating").assertIsSelected()
        composeRule.onNodeWithTag("floating_nav_bar").assertExists()

        composeRule.onNodeWithText("Classic").performScrollTo().performClick()
        assertEquals(NavBarStyle.CLASSIC, SettingsStore(composeRule.activity).navBarStyle)
        composeRule.onNodeWithTag("classic_nav_bar").assertExists()
        assertFlatBackToMoreHome()

        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText("Classic").performScrollTo().assertIsSelected()
        composeRule.onNodeWithText("Floating").performScrollTo().performClick()
        assertEquals(NavBarStyle.FLOATING, SettingsStore(composeRule.activity).navBarStyle)
        composeRule.onNodeWithTag("floating_nav_bar").assertExists()
    }

    @Test
    fun bothNavBarStylesExposeAllFourTabsAndKeepCalculatorState() {
        val ctcLabel = composeRule.activity.getString(R.string.salary_ctc_label)
        for (style in NavigationBarStyleCases.styles) {
            selectNavBarStyle(style)
            val field = amountField(ctcLabel)
            if (displayedAmount(ctcLabel).isNotEmpty()) {
                field.performTextClearance()
                composeRule.waitForIdle()
            }
            field.performTextInput("600000")
            composeRule.waitForIdle()
            assertEquals("6,00,000", displayedAmount(ctcLabel))

            openTab("Income Tax")
            openTab("Compare")
            openTab("More")
            openTab("Salary")
            assertEquals("6,00,000", displayedAmount(ctcLabel))
        }
    }

    @Test
    fun floatingNavPillGlideTargetsSelectedTab() {
        // style defaults to FLOATING
        val before =
            composeRule
                .onNodeWithTag("floating_nav_pill")
                .fetchSemanticsNode()
                .boundsInRoot.center

        openTab("More")
        composeRule.waitForIdle()

        val after =
            composeRule
                .onNodeWithTag("floating_nav_pill")
                .fetchSemanticsNode()
                .boundsInRoot.center
        assertTrue("Pill should move rightward to the More tab, x $after -> $before", after.x > before.x)
    }

    @Test
    fun floatingContentReserve_shrinksWhenCompact() {
        assertEquals(84.dp, floatingContentReserve(compact = false)) // 72 + 12
        assertEquals(68.dp, floatingContentReserve(compact = true)) // 56 + 12
    }

    private fun selectNavBarStyle(style: NavBarStyle) {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText(style.label).performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFlatBackToMoreHome()
        openTab("Salary")
    }
}
