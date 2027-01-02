// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.shiv.salarycalc.ui.feature.more.helpers.HraCalculatorScreen
import app.shiv.salarycalc.ui.feature.more.helpers.Section80CTrackerScreen
import app.shiv.salarycalc.ui.feature.more.helpers.Section80DTrackerScreen
import app.shiv.salarycalc.ui.feature.more.info.InfoAboutSettingsScreen
import app.shiv.salarycalc.ui.feature.more.info.PrivacySettingsScreen
import app.shiv.salarycalc.ui.feature.more.info.TaxReferenceSettingsScreen
import app.shiv.salarycalc.ui.feature.settings.SettingsScreen
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode

/** Dispatches More tab destinations (#264). */
@Composable
internal fun MoreScreen(
    route: MoreRoute,
    state: CalculatorState,
    modifier: Modifier = Modifier,
    onOpenEntry: (MoreRoute) -> Unit = {},
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    hapticFeedback: Boolean,
    onHapticFeedbackChange: (Boolean) -> Unit,
    blockScreenshots: Boolean,
    onBlockScreenshotsChange: (Boolean) -> Unit,
    navBarStyle: NavBarStyle,
    onNavBarStyleChange: (NavBarStyle) -> Unit,
    moreLayout: MoreLayout,
    onMoreLayoutChange: (MoreLayout) -> Unit,
    onResetSettings: () -> Unit,
) {
    when (route) {
        MoreRoute.ROOT -> {
            MoreHomeScreen(modifier = modifier, layout = moreLayout, onOpenEntry = onOpenEntry)
        }

        MoreRoute.HRA_CALCULATOR -> {
            HraCalculatorScreen(state = state, modifier = modifier)
        }

        MoreRoute.TRACKER_80C -> {
            Section80CTrackerScreen(state = state, modifier = modifier)
        }

        MoreRoute.TRACKER_80D -> {
            Section80DTrackerScreen(state = state, modifier = modifier)
        }

        MoreRoute.TAX_REFERENCE -> {
            TaxReferenceSettingsScreen(modifier)
        }

        MoreRoute.GLOSSARY -> {
            GlossaryScreen(modifier)
        }

        MoreRoute.PRIVACY -> {
            PrivacySettingsScreen(modifier)
        }

        MoreRoute.ABOUT -> {
            InfoAboutSettingsScreen(modifier)
        }

        MoreRoute.SETTINGS -> {
            SettingsScreen(
                modifier = modifier,
                themeMode = themeMode,
                onThemeChange = onThemeChange,
                dynamicColor = dynamicColor,
                onDynamicColorChange = onDynamicColorChange,
                hapticFeedback = hapticFeedback,
                onHapticFeedbackChange = onHapticFeedbackChange,
                blockScreenshots = blockScreenshots,
                onBlockScreenshotsChange = onBlockScreenshotsChange,
                navBarStyle = navBarStyle,
                onNavBarStyleChange = onNavBarStyleChange,
                moreLayout = moreLayout,
                onMoreLayoutChange = onMoreLayoutChange,
                onResetSettings = onResetSettings,
            )
        }
    }
}
