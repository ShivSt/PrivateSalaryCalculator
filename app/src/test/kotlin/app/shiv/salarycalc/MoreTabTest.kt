// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.shiv.salarycalc.ui.feature.more.MoreCategory
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.feature.more.moreEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** More tab: categories, entries, cohesive slide and flat Back (#264, #262). */
internal data class MoreSubPageCase(
    val route: MoreRoute,
    val title: String,
    val bodyMarker: String,
)

class MoreTabTest : ComposeUiTestBase() {
    @Test
    fun moreEntriesCoverEveryRouteAndCategory() {
        assertEquals(
            MoreRoute.entries.toSet() - MoreRoute.ROOT,
            MoreTabCases.routes.toSet(),
        )
        assertEquals(
            MoreTabCases.routes.toSet(),
            moreEntries.map { it.route }.toSet(),
        )
        assertEquals(
            MoreCategory.entries.toSet(),
            moreEntries.map { it.category }.toSet(),
        )
    }

    @Test
    fun moreHome_showsEveryCategoryAndEntry() {
        openMoreTab()
        for (category in MoreCategory.entries) {
            val heading = composeRule.onNodeWithTag("more_category_${category.name}").performScrollTo()
            heading.assertIsDisplayed()
            assertTrue(
                "More category ${category.name} should expose heading semantics",
                heading.fetchSemanticsNode().config.contains(SemanticsProperties.Heading),
            )
        }
        for (route in MoreTabCases.routes) {
            composeRule.onNodeWithTag("more_row_${route.name}").performScrollTo().assertIsDisplayed()
        }
        captureScreen("more_tab_view")
    }

    @Test
    fun backFromAnyMoreEntryReturnsToMoreHome_thenSwitchingTabsClosesIt() {
        openMoreTab()
        for (case in MoreTabCases.cases(composeRule.activity)) {
            openMoreEntry(case.route)
            assertFlatBackToMoreHome()
        }
        openMoreEntry(MoreRoute.SETTINGS)
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("more_row_SETTINGS").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isEmpty()
        }
        openTab("Salary")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("more_row_SETTINGS").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun titleAndContentSlideTogetherAsOneUnit_forEveryMoreEntry() {
        openMoreTab()
        for (case in MoreTabCases.cases(composeRule.activity)) {
            // Scroll with autoAdvance on before freezing the clock for the mid-slide check.
            scrollToMoreRow(case.route)
            assertCohesiveSlide(case.title, case.bodyMarker) {
                composeRule.onNodeWithTag("more_row_${case.route.name}").performClick()
            }
            composeRule.waitForIdle()
            assertFlatBackToMoreHome()
        }
    }

    @Test
    fun helperScreensShareTheSameInMemoryCalculatorState() {
        amountField(composeRule.activity.getString(R.string.salary_ctc_label))
            .performTextInput("600000")
        composeRule.waitForIdle()
        openMoreTab()
        openMoreEntry(MoreRoute.HRA_CALCULATOR)
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.button_fill_hra_from_salary))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.label_basic_salary_annual))
            .assertExists()
        assertFlatBackToMoreHome()
        openMoreEntry(MoreRoute.TRACKER_80C)
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.label_ppf_annual))
            .assertExists()
    }
}

/** More-owned case data, shared with the accessibility walk and contract guard (#262). */
internal object MoreTabCases {
    val routes: List<MoreRoute> =
        MoreRoute.entries.filter { it != MoreRoute.ROOT }

    val bodyMarkerNames: Map<MoreRoute, String> =
        mapOf(
            MoreRoute.HRA_CALCULATOR to "label_rent_paid",
            MoreRoute.TRACKER_80C to "label_ppf_annual",
            MoreRoute.TRACKER_80D to "label_80d_self",
            MoreRoute.TAX_REFERENCE to "tax_ref_sub_income_slabs",
            MoreRoute.GLOSSARY to "glossary_cat_income",
            MoreRoute.PRIVACY to "about_privacy_intro",
            MoreRoute.ABOUT to "about_features_title",
            MoreRoute.SETTINGS to "settings_group_display",
        )

    fun cases(activity: MainActivity): List<MoreSubPageCase> =
        routes.map { route ->
            MoreSubPageCase(
                route = route,
                title = activity.getString(route.titleRes),
                bodyMarker = amountString(activity, requireNotNull(bodyMarkerNames[route])),
            )
        }
}
