// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import app.shiv.salarycalc.ui.feature.more.GlossaryCategory
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.feature.more.glossarySections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Opt-in categorized Glossary on the More tab (#267, #262). */
class GlossaryTest : ComposeUiTestBase() {
    @Test
    fun glossarySectionsCoverEveryCategoryWithTerms() {
        assertEquals(GlossaryCategory.entries.toSet(), glossarySections.map { it.category }.toSet())
        assertTrue("Every glossary category needs terms", glossarySections.all { it.terms.isNotEmpty() })
    }

    @Test
    fun glossaryOpensWithSemanticHeadingsAndDefinitions_forEveryCategory() {
        openMoreTab()
        openMoreEntry(MoreRoute.GLOSSARY)
        for (section in glossarySections) {
            val heading = composeRule.onNodeWithTag("glossary_category_${section.category.name}")
            heading.performScrollTo()
            assertTrue(
                "${section.category.name} heading should expose heading semantics",
                heading.fetchSemanticsNode().config.contains(SemanticsProperties.Heading),
            )
            val firstTerm = section.terms.first()
            composeRule
                .onNodeWithTag("glossary_term_${firstTerm.termRes}")
                .performScrollTo()
                .assertIsDisplayed()
            composeRule
                .onNodeWithText(composeRule.activity.getString(firstTerm.definitionRes))
                .performScrollTo()
                .assertIsDisplayed()
        }
        assertFlatBackToMoreHome()
    }
}
