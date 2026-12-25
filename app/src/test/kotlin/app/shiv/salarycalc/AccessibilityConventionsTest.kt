// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Verifies the rendered accessibility tree rather than source wording (#208): every
 * clickable control without visible text needs a content description for TalkBack.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class AccessibilityConventionsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun iconOnlyControlsHaveContentDescriptionsOnEveryDestination() {
        assertControlsHaveContentDescriptions("Salary")
        for (tab in listOf("Income Tax", "Compare")) {
            composeRule.onNodeWithText(tab).performClick()
            composeRule.waitForIdle()
            assertControlsHaveContentDescriptions(tab)
        }
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
        }
        assertControlsHaveContentDescriptions("Settings")
    }

    private fun assertControlsHaveContentDescriptions(screen: String) {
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
}
