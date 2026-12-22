// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.shiv.salarycalc.ui.theme.DarkBackground
import app.shiv.salarycalc.ui.theme.LightBackground
import app.shiv.salarycalc.ui.theme.SalaryCalcTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Verifies that toggling [SalaryCalcTheme] actually applies the light/dark color schemes (#33). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric 4.18.1 (latest stable) has no API 37 runtime here, so the UI tests stay
// on API 35 until the upgrade tracked in #154. The app itself targets 37.
@Config(sdk = [35])
class ThemeComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun switchingDarkTheme_appliesDarkThenLightBackground() {
        val darkTheme = mutableStateOf(true)
        var background: Color? = null
        composeRule.setContent {
            SalaryCalcTheme(darkTheme = darkTheme.value, dynamicColor = false) {
                background = MaterialTheme.colorScheme.background
            }
        }
        composeRule.waitForIdle()
        assertEquals(DarkBackground, background)

        darkTheme.value = false
        composeRule.waitForIdle()
        assertEquals(LightBackground, background)
    }
}
