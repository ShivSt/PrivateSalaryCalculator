package app.shiv.salarycalc

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the main screens with Robolectric's native graphics and writes PNGs to
 * `app/build/screenshots` (uploaded as a CI artifact). These are real Compose renders
 * rather than hand-drawn mockups, giving issue #87 a repeatable way to refresh the
 * README previews without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotCaptureTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterCtc(amount: String) {
        composeRule.onNode(hasSetTextAction() and hasText("Annual CTC (Cost to Company)"))
            .performScrollTo()
            .performTextInput(amount)
        composeRule.waitForIdle()
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun salaryScreen() {
        enterCtc("1200000")
        capture("salary")
    }

    @Test
    fun taxScreen() {
        composeRule.onNodeWithText("Income Tax").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction() and hasText("Annual income (gross salary)"))
            .performScrollTo()
            .performTextInput("2000000")
        capture("tax")
    }

    @Test
    fun compareScreen() {
        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()
        val ctcFields = composeRule.onAllNodes(
            hasSetTextAction() and hasText("Annual CTC (Cost to Company)")
        )
        ctcFields[0].performScrollTo().performTextInput("1200000")
        ctcFields[1].performScrollTo().performTextInput("1800000")
        capture("compare")
    }

    @Test
    fun settingsScreen() {
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        capture("settings")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi-night")
    fun compareScreenDark() {
        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()
        val ctcFields = composeRule.onAllNodes(
            hasSetTextAction() and hasText("Annual CTC (Cost to Company)")
        )
        ctcFields[0].performScrollTo().performTextInput("1200000")
        ctcFields[1].performScrollTo().performTextInput("1800000")
        capture("compare-dark")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi-night")
    fun settingsScreenDark() {
        composeRule.onNodeWithContentDescription("Open settings").performClick()
        capture("settings-dark")
    }
}
