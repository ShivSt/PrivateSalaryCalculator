// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.shiv.salarycalc.ui.theme.ThemeMode

/** Settings destination dispatcher; all Settings-specific screens live in ui/feature/settings/. */
@Composable
fun SettingsScreen(
    route: SettingsRoute,
    modifier: Modifier = Modifier,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    hapticFeedback: Boolean = true,
    onHapticFeedbackChange: (Boolean) -> Unit = {},
    blockScreenshots: Boolean = false,
    onBlockScreenshotsChange: (Boolean) -> Unit = {},
    onOpenRoute: (SettingsRoute) -> Unit = {},
) {
    when (route) {
        SettingsRoute.ROOT -> {
            SettingsHomeScreen(
                modifier = modifier,
                onOpenRoute = onOpenRoute,
            )
        }

        SettingsRoute.APPEARANCE -> {
            AppearanceSettingsScreen(
                modifier = modifier,
                themeMode = themeMode,
                onThemeChange = onThemeChange,
                dynamicColor = dynamicColor,
                onDynamicColorChange = onDynamicColorChange,
                hapticFeedback = hapticFeedback,
                onHapticFeedbackChange = onHapticFeedbackChange,
                blockScreenshots = blockScreenshots,
                onBlockScreenshotsChange = onBlockScreenshotsChange,
            )
        }

        SettingsRoute.TAX_REFERENCE -> {
            TaxReferenceSettingsScreen(modifier)
        }

        SettingsRoute.PRIVACY -> {
            PrivacySettingsScreen(modifier)
        }

        SettingsRoute.ABOUT -> {
            InfoAboutSettingsScreen(modifier)
        }
    }
}
