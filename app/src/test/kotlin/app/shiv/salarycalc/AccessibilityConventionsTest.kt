// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue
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

    @Test
    fun sectionTitlesAreHeadingsForTalkBackNavigation() {
        composeRule.waitForIdle()
        val headings = mutableListOf<String>()
        fun visit(node: SemanticsNode) {
            if (node.config.contains(SemanticsProperties.Heading)) {
                headings += node.config
                    .getOrNull(SemanticsProperties.Text)
                    .orEmpty()
                    .joinToString(" ")
                    .trim()
            }
            node.children.forEach(::visit)
        }
        visit(composeRule.onRoot().fetchSemanticsNode())
        assertTrue("expected section titles exposed as headings, found: $headings", headings.any { it.isNotEmpty() })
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
