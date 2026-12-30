// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode

/**
 * Settings home (#264): Appearance controls are expanded directly here rather than
 * behind a separate sub-page. Additional sections can be added to this list later.
 */
@Composable
internal fun SettingsHomeScreen(
    modifier: Modifier = Modifier,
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
        navBarStyle = navBarStyle,
        onNavBarStyleChange = onNavBarStyleChange,
        moreLayout = moreLayout,
        onMoreLayoutChange = onMoreLayoutChange,
        onResetSettings = onResetSettings,
    )
}
