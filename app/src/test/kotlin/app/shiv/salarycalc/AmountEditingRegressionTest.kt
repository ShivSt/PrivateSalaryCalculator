// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Regression tests for #242: grouped amount fields must stay editable digit by digit. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class AmountEditingRegressionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun amountField(): SemanticsNodeInteraction =
        composeRule
            .onNode(hasSetTextAction() and hasText("Annual CTC (Cost to Company)"))
            .performScrollTo()

    private fun displayedAmount(): String =
        amountField()
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.EditableText)
            ?.text
            .orEmpty()

    @Test
    fun backspaceAfterEnteringGroupedAmount_deletesOneDigitAtATime() {
        val field = amountField()
        field.performTextInput("1234567")
        composeRule.waitForIdle()
        assertEquals("12,34,567", displayedAmount())

        for (expected in listOf("1,23,456", "12,345", "1,234", "123", "12", "1", "")) {
            field.performKeyInput { pressKey(Key.Backspace) }
            composeRule.waitForIdle()
            assertEquals("Backspace should remove exactly one digit", expected, displayedAmount())
        }
    }

    @Test
    fun caretCanBePlacedBetweenDigits_andInsertedDigitCanBeBackspaced() {
        val field = amountField()
        field.performTextInput("1234567")
        composeRule.waitForIdle()
        assertEquals("12,34,567", displayedAmount())

        // Selection offsets address the ungrouped text; insert after the third digit.
        field.performTextInputSelection(TextRange(3))
        field.performTextInput("9")
        composeRule.waitForIdle()
        assertEquals("1,23,94,567", displayedAmount())

        field.performKeyInput { pressKey(Key.Backspace) }
        composeRule.waitForIdle()
        assertEquals("12,34,567", displayedAmount())
    }

    @Test
    fun pastedGroupedAmount_thenBackspace_removesOneDigit() {
        val field = amountField()
        field.performTextInput("12,34,567")
        composeRule.waitForIdle()
        assertEquals("12,34,567", displayedAmount())

        field.performKeyInput { pressKey(Key.Backspace) }
        composeRule.waitForIdle()
        assertEquals("1,23,456", displayedAmount())
    }
}
