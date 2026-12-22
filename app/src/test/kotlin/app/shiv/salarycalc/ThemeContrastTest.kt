// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.graphics.Color
import app.shiv.salarycalc.ui.theme.DarkBackground
import app.shiv.salarycalc.ui.theme.DarkDeduction
import app.shiv.salarycalc.ui.theme.DarkPositive
import app.shiv.salarycalc.ui.theme.DarkSurface
import app.shiv.salarycalc.ui.theme.DarkSurfaceVariant
import app.shiv.salarycalc.ui.theme.LightBackground
import app.shiv.salarycalc.ui.theme.LightDeduction
import app.shiv.salarycalc.ui.theme.LightPositive
import app.shiv.salarycalc.ui.theme.LightSurface
import app.shiv.salarycalc.ui.theme.LightSurfaceVariant
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** WCAG 2.1 contrast guard for the app's semantic positive/deduction colors (issue #13). */
class ThemeContrastTest {
    private fun linear(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double = 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    @Test
    fun semanticColors_meetContrastOnLightAndDarkSurfaces() {
        val checks =
            listOf(
                Triple("light positive on surface", LightPositive, LightSurface),
                Triple("light positive on variant", LightPositive, LightSurfaceVariant),
                Triple("light positive on background", LightPositive, LightBackground),
                Triple("light deduction on surface", LightDeduction, LightSurface),
                Triple("light deduction on variant", LightDeduction, LightSurfaceVariant),
                Triple("light deduction on background", LightDeduction, LightBackground),
                Triple("dark positive on surface", DarkPositive, DarkSurface),
                Triple("dark positive on variant", DarkPositive, DarkSurfaceVariant),
                Triple("dark positive on background", DarkPositive, DarkBackground),
                Triple("dark deduction on surface", DarkDeduction, DarkSurface),
                Triple("dark deduction on variant", DarkDeduction, DarkSurfaceVariant),
                Triple("dark deduction on background", DarkDeduction, DarkBackground),
            )
        for ((name, fg, bg) in checks) {
            val ratio = contrast(fg, bg)
            assertTrue("$name contrast %.2f is below 4.5:1".format(ratio), ratio >= 4.5)
        }
    }
}
