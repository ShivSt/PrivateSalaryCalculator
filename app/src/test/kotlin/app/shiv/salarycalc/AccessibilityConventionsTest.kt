// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import org.junit.Test

/**
 * Verifies the rendered accessibility tree rather than source wording (#208, #261, #262):
 * every clickable control without visible text needs a content description for TalkBack
 * on every tab, on More home and on every More destination.
 */
class AccessibilityConventionsTest : ComposeUiTestBase() {
    @Test
    fun iconOnlyControlsHaveContentDescriptionsOnEveryDestination() {
        assertControlsHaveContentDescriptions("Salary")
        for (tab in AccessibilityCases.tabs(composeRule.activity)) {
            openTab(tab)
            assertControlsHaveContentDescriptions(tab)
        }
        openMoreTab()
        assertControlsHaveContentDescriptions("More")
        for (case in MoreTabCases.cases(composeRule.activity)) {
            openMoreEntry(case.route)
            assertControlsHaveContentDescriptions(case.title)
            assertFlatBackToMoreHome()
        }
    }
}

/** Owned by the accessibility test; checked against production tabs by the contract guard. */
internal object AccessibilityCases {
    val tabResourceNames: List<String> =
        listOf("tab_salary", "tab_tax", "tab_compare", "tab_more")

    fun tabs(activity: MainActivity): List<String> =
        tabResourceNames.map { name ->
            val id = activity.resources.getIdentifier(name, "string", activity.packageName)
            activity.getString(id)
        }
}
