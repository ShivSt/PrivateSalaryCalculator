// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.components.LocalHapticsEnabled
import app.shiv.salarycalc.ui.theme.SalaryCalcTheme
import app.shiv.salarycalc.ui.theme.ThemeMode

/** Compose root: owns the on-device appearance, navigation and privacy preferences and the app shell. */
@Composable
internal fun AppRoot(
    store: SettingsStore,
    requestedTab: Int?,
    onRequestedTabHandled: () -> Unit,
    onBlockScreenshotsFlagChanged: (Boolean) -> Unit,
) {
    var themeMode by remember { mutableStateOf(store.themeMode) }
    var dynamicColor by remember { mutableStateOf(store.dynamicColor) }
    var hapticsEnabled by remember { mutableStateOf(store.hapticFeedback) }
    var blockCapture by remember { mutableStateOf(store.blockScreenshots) }
    var navBarStyle by remember { mutableStateOf(store.navBarStyle) }
    var moreLayout by remember { mutableStateOf(store.moreLayout) }
    val darkTheme =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    CompositionLocalProvider(LocalHapticsEnabled provides hapticsEnabled) {
        SalaryCalcTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
            Surface(color = MaterialTheme.colorScheme.background) {
                AppScaffold(
                    requestedTab = requestedTab,
                    onRequestedTabHandled = onRequestedTabHandled,
                    themeMode = themeMode,
                    onThemeChange = {
                        themeMode = it
                        store.themeMode = it
                    },
                    dynamicColor = dynamicColor,
                    onDynamicColorChange = {
                        dynamicColor = it
                        store.dynamicColor = it
                    },
                    hapticFeedback = hapticsEnabled,
                    onHapticFeedbackChange = {
                        hapticsEnabled = it
                        store.hapticFeedback = it
                    },
                    blockScreenshots = blockCapture,
                    onBlockScreenshotsChange = { enabled ->
                        blockCapture = enabled
                        store.blockScreenshots = enabled
                        onBlockScreenshotsFlagChanged(enabled)
                    },
                    navBarStyle = navBarStyle,
                    onNavBarStyleChange = {
                        navBarStyle = it
                        store.navBarStyle = it
                    },
                    moreLayout = moreLayout,
                    onMoreLayoutChange = {
                        moreLayout = it
                        store.moreLayout = it
                    },
                )
            }
        }
    }
}
