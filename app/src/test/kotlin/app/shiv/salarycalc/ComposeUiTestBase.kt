// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipeUp
import app.shiv.salarycalc.ui.feature.more.MoreCategory
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.formatAmountInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import java.io.File
import kotlin.math.abs

internal fun hasRole(role: Role): SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

/**
 * Shared Android Compose fixture and page-agnostic UI behavior assertions (#261, #262).
 *
 * Feature/page test classes inherit this fixture and call these primitives with their own
 * parameterized data sets; this base contains no page-specific data tables or tests.
 */
abstract class ComposeUiTestBase : ComposeRobolectricBase() {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** Capture the whole screen or a tagged component to `app/build/captures/<name>.png`. */
    fun captureScreen(name: String): File = composeRule.onRoot().capturePng(name)

    fun captureTag(
        tag: String,
        name: String,
    ): File = composeRule.onNodeWithTag(tag).capturePng(name)

    fun openTab(tab: String) {
        composeRule.onNode(hasRole(Role.Tab) and hasText(tab)).performClick()
        composeRule.waitForIdle()
    }

    fun openMoreTab() {
        openTab("More")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("more_list_layout").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("more_cards_grid").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    fun openMoreEntry(route: MoreRoute) {
        scrollToMoreRow(route).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isNotEmpty()
        }
    }

    fun isCardsLayout(): Boolean = composeRule.onAllNodesWithTag("more_cards_grid").fetchSemanticsNodes().isNotEmpty()

    /** Scrolls the row into view, clear of the floating capsule where needed. */
    fun scrollToMoreRow(route: MoreRoute): SemanticsNodeInteraction {
        val row = composeRule.onNodeWithTag("more_row_${route.name}")
        if (isCardsLayout()) {
            val grid = composeRule.onNodeWithTag("more_cards_grid")
            grid.performScrollToNode(hasTestTag("more_row_${route.name}"))
            repeat(3) {
                val capsuleTop =
                    composeRule
                        .onAllNodesWithTag("floating_nav_bar")
                        .fetchSemanticsNodes()
                        .firstOrNull()
                        ?.boundsInRoot
                        ?.top ?: return@repeat
                if (row.fetchSemanticsNode().boundsInRoot.bottom <= capsuleTop) return@repeat
                grid.performTouchInput {
                    swipeUp(startY = height * 0.8f, endY = height * 0.35f)
                }
                composeRule.waitForIdle()
            }
        } else {
            row.performScrollTo()
        }
        return row
    }

    fun scrollToMoreCategory(category: MoreCategory): SemanticsNodeInteraction {
        val tag = "more_category_${category.name}"
        val heading = composeRule.onNodeWithTag(tag)
        if (isCardsLayout()) {
            composeRule.onNodeWithTag("more_cards_grid").performScrollToNode(hasTestTag(tag))
        } else {
            heading.performScrollTo()
        }
        return heading
    }

    /** Shared #243 flat-Back assertion: Back from any More sub-page returns to More home. */
    fun assertFlatBackToMoreHome() {
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            (
                composeRule.onAllNodesWithTag("more_list_layout").fetchSemanticsNodes().isNotEmpty() ||
                    composeRule.onAllNodesWithTag("more_cards_grid").fetchSemanticsNodes().isNotEmpty()
            ) &&
                composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isEmpty()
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
            // still carries the same label during the transition. Heavier sub-pages may need
            // a couple of extra frames to compose their top bar while the clock is frozen.
            var titleNodes =
                composeRule
                    .onAllNodes(hasTestTag("collapsing_title") and hasText(title))
                    .fetchSemanticsNodes()
            repeat(3) {
                if (titleNodes.isNotEmpty()) return@repeat
                composeRule.mainClock.advanceTimeByFrame()
                titleNodes =
                    composeRule
                        .onAllNodes(hasTestTag("collapsing_title") and hasText(title))
                        .fetchSemanticsNodes()
            }
            assertEquals(
                "$title: expected one incoming collapsing title mid-slide, found ${titleNodes.size}",
                1,
                titleNodes.size,
            )
            val titleLeft = titleNodes.single().boundsInRoot.left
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
                .onAllNodes(hasSetTextAction() and hasText(label))[occurrence]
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
