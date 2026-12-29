// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.feature.more.MoreCategory
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** More tab list/card layouts, preference persistence and shared entry contract (#266, #262). */
internal object MoreLayoutCases {
    val layouts: List<MoreLayout> = MoreLayout.entries.toList()
}

class MoreLayoutTest : ComposeUiTestBase() {
    @Test
    fun moreLayoutDefaultsToList_andPersistsAfterSwitchToCards() {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText("List").assertIsSelected()
        assertTrue(
            "More home stays composed underneath Settings",
            composeRule.onAllNodesWithTag("more_list_layout").fetchSemanticsNodes().isNotEmpty(),
        )

        composeRule.onNodeWithText("Cards").performScrollTo().performClick()
        assertEquals(MoreLayout.CARDS, SettingsStore(composeRule.activity).moreLayout)
        assertFlatBackToMoreHome()
        assertTrue(
            "Cards layout should be shown",
            composeRule.onAllNodesWithTag("more_cards_grid").fetchSemanticsNodes().isNotEmpty(),
        )

        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText("Cards").performScrollTo().assertIsSelected()
        composeRule.onNodeWithText("List").performScrollTo().performClick()
        assertEquals(MoreLayout.LIST, SettingsStore(composeRule.activity).moreLayout)
        assertFlatBackToMoreHome()
        assertTrue(
            "List layout should be shown",
            composeRule.onAllNodesWithTag("more_list_layout").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun bothLayoutsExposeEveryCategoryAndEntry_andOpenSubPages() {
        for (layout in MoreLayoutCases.layouts) {
            selectMoreLayout(layout)
            for (category in MoreCategory.entries) {
                scrollToMoreCategory(category)
                composeRule.onNodeWithTag("more_category_${category.name}").assertIsDisplayed()
            }
            for (route in MoreTabCases.routes) {
                if (isCardsLayout()) {
                    composeRule
                        .onNodeWithTag("more_cards_grid")
                        .performScrollToNode(hasTestTag("more_row_${route.name}"))
                }
                composeRule
                    .onNodeWithTag("more_row_${route.name}")
                    .performScrollTo()
                    .assertIsDisplayed()
            }
            scrollToMoreRow(MoreRoute.TAX_REFERENCE)
                .performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isNotEmpty()
            }
            assertFlatBackToMoreHome()
        }
    }

    private fun selectMoreLayout(layout: MoreLayout) {
        openMoreTab()
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.onNodeWithText(layout.label).performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFlatBackToMoreHome()
    }
}
