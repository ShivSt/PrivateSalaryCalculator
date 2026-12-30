// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode

/** Settings destination; Appearance is expanded inline (#264). */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    hapticFeedback: Boolean = true,
    onHapticFeedbackChange: (Boolean) -> Unit = {},
    blockScreenshots: Boolean = false,
    onBlockScreenshotsChange: (Boolean) -> Unit = {},
    navBarStyle: NavBarStyle,
    onNavBarStyleChange: (NavBarStyle) -> Unit,
    moreLayout: MoreLayout,
    onMoreLayoutChange: (MoreLayout) -> Unit,
    onResetSettings: () -> Unit,
) {
    SettingsHomeScreen(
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
