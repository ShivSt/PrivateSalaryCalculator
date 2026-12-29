// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import app.shiv.salarycalc.ui.feature.settings.SettingsRoute
import org.junit.Assert.assertEquals
import org.junit.Test

/** Flat Settings sub-page navigation and cohesive slide transitions (#243, #258, #262). */
internal data class SettingsSubPageCase(
    val route: SettingsRoute,
    val title: String,
    val bodyMarker: String,
)

class SettingsNavigationTest : ComposeUiTestBase() {
    @Test
    fun subPageCasesCoverEverySettingsRoute() {
        assertEquals(
            SettingsRoute.entries.toSet() - SettingsRoute.ROOT,
            SettingsNavigationCases.routes.toSet(),
        )
        assertEquals(
            SettingsRoute.entries.toSet() - SettingsRoute.ROOT,
            SettingsNavigationCases.subPages(composeRule.activity).map { it.route }.toSet(),
        )
    }

    @Test
    fun backFromAnySubPageReturnsToSettingsHome_thenBackClosesSettings() {
        openSettingsHome()
        for (case in SettingsNavigationCases.subPages(composeRule.activity)) {
            openSettingsRow(case.route)
            assertFlatBackToSettingsHome()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("settings_row_${case.route.name}").fetchSemanticsNodes().isNotEmpty()
            }
        }
        openSettingsRow(SettingsRoute.ABOUT)
        assertFlatBackToSettingsHome()
        closeSettingsWithSystemBack()
        composeRule.onNodeWithTag("settings_row_ABOUT").assertDoesNotExist()
    }

    @Test
    fun subPageTitleAndContentSlideTogetherAsOneUnit_forEverySubPage() {
        openSettingsHome()
        for (case in SettingsNavigationCases.subPages(composeRule.activity)) {
            assertCohesiveSlide(case.title, case.bodyMarker) {
                composeRule.onNodeWithTag("settings_row_${case.route.name}").performClick()
            }
            composeRule.waitForIdle()
            assertFlatBackToSettingsHome()
        }
    }
}

/** Settings-owned case data, shared with the generic accessibility walk and contract guard. */
internal object SettingsNavigationCases {
    val routes: List<SettingsRoute> =
        listOf(
            SettingsRoute.APPEARANCE,
            SettingsRoute.TAX_REFERENCE,
            SettingsRoute.PRIVACY,
            SettingsRoute.ABOUT,
        )

    private val bodyMarkerNames =
        mapOf(
            SettingsRoute.APPEARANCE to "about_theme",
            SettingsRoute.TAX_REFERENCE to "tax_ref_sub_income_slabs",
            SettingsRoute.PRIVACY to "about_privacy_intro",
            SettingsRoute.ABOUT to "about_features_title",
        )

    fun subPages(activity: MainActivity): List<SettingsSubPageCase> =
        routes.map { route ->
            val res = activity.resources
            val markerName = requireNotNull(bodyMarkerNames[route]) { "Missing body marker for $route" }
            SettingsSubPageCase(
                route = route,
                title = activity.getString(route.titleRes),
                bodyMarker = activity.getString(res.getIdentifier(markerName, "string", activity.packageName)),
            )
        }
}
