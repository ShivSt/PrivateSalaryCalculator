// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** App-specific semantic colors that Material's ColorScheme doesn't provide. */
@Immutable
data class SalaryCalcColors(
    val positive: Color,
    val deduction: Color,
)

private val LightSemanticColors =
    SalaryCalcColors(
        positive = LightPositive,
        deduction = LightDeduction,
    )

private val DarkSemanticColors =
    SalaryCalcColors(
        positive = DarkPositive,
        deduction = DarkDeduction,
    )

val LocalSalaryCalcColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColors =
    lightColorScheme(
        primary = LightPrimary,
        onPrimary = Color.White,
        secondary = LightSecondary,
        primaryContainer = Color(0xFFA7F0DE),
        onPrimaryContainer = Color(0xFF00201A),
        secondaryContainer = Color(0xFFB7E5D8),
        onSecondaryContainer = Color(0xFF0B3B31),
        background = LightBackground,
        onBackground = Color(0xFF171D1B),
        surface = LightSurface,
        onSurface = Color(0xFF171D1B),
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = Color(0xFF3F4945),
    )

private val DarkColors =
    darkColorScheme(
        primary = DarkPrimary,
        onPrimary = Color(0xFF00382C),
        secondary = DarkSecondary,
        primaryContainer = Color(0xFF14493C),
        onPrimaryContainer = Color(0xFFA7F0DE),
        secondaryContainer = Color(0xFF234A40),
        onSecondaryContainer = Color(0xFFCDE8E0),
        background = DarkBackground,
        onBackground = Color(0xFFDFE4E0),
        surface = DarkSurface,
        onSurface = Color(0xFFDFE4E0),
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = Color(0xFFBFC9C3),
    )

@Composable
fun SalaryCalcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                DarkColors
            }

            else -> {
                LightColors
            }
        }
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    CompositionLocalProvider(LocalSalaryCalcColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            content = content,
        )
    }
}
