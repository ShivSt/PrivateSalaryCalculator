// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.settings.SettingsSnapshot
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.components.LocalBottomContentSpacer
import app.shiv.salarycalc.ui.components.LocalHapticsEnabled
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.SalaryCalcTheme
import app.shiv.salarycalc.ui.theme.ThemeMode
import kotlinx.coroutines.launch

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

    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    var undoSnapshot by remember { mutableStateOf<SettingsSnapshot?>(null) }

    fun applySnapshot(snapshot: SettingsSnapshot) {
        themeMode = snapshot.themeMode
        dynamicColor = snapshot.dynamicColor
        hapticsEnabled = snapshot.hapticFeedback
        blockCapture = snapshot.blockScreenshots
        navBarStyle = snapshot.navBarStyle
        moreLayout = snapshot.moreLayout
        store.apply(snapshot)
        onBlockScreenshotsFlagChanged(snapshot.blockScreenshots)
    }

    // Any manual preference change while the Undo snackbar is visible dismisses it so a
    // stale snapshot cannot overwrite the user's new choice (#269).
    fun dismissUndo() {
        undoSnapshot = null
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    val resetSettings = {
        dismissUndo()
        val previous = store.snapshot()
        undoSnapshot = previous
        applySnapshot(SettingsSnapshot())
    }

    LaunchedEffect(undoSnapshot) {
        val snapshot = undoSnapshot ?: return@LaunchedEffect
        val result =
            snackbarHostState.showSnackbar(
                message = resources.getString(R.string.settings_reset_done),
                actionLabel = resources.getString(R.string.settings_reset_undo),
                duration = SnackbarDuration.Short,
            )
        if (result == SnackbarResult.ActionPerformed) {
            applySnapshot(snapshot)
        }
        undoSnapshot = null
    }

    val darkTheme =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    CompositionLocalProvider(
        LocalHapticsEnabled provides hapticsEnabled,
        LocalBottomContentSpacer provides if (navBarStyle == NavBarStyle.FLOATING) 88.dp else 0.dp,
    ) {
        SalaryCalcTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
                Surface(
                    modifier = Modifier.padding(innerPadding),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppScaffold(
                        requestedTab = requestedTab,
                        onRequestedTabHandled = onRequestedTabHandled,
                        themeMode = themeMode,
                        onThemeChange = {
                            dismissUndo()
                            themeMode = it
                            store.themeMode = it
                        },
                        dynamicColor = dynamicColor,
                        onDynamicColorChange = {
                            dismissUndo()
                            dynamicColor = it
                            store.dynamicColor = it
                        },
                        hapticFeedback = hapticsEnabled,
                        onHapticFeedbackChange = {
                            dismissUndo()
                            hapticsEnabled = it
                            store.hapticFeedback = it
                        },
                        blockScreenshots = blockCapture,
                        onBlockScreenshotsChange = { enabled ->
                            dismissUndo()
                            blockCapture = enabled
                            store.blockScreenshots = enabled
                            onBlockScreenshotsFlagChanged(enabled)
                        },
                        navBarStyle = navBarStyle,
                        onNavBarStyleChange = {
                            dismissUndo()
                            navBarStyle = it
                            store.navBarStyle = it
                        },
                        moreLayout = moreLayout,
                        onMoreLayoutChange = {
                            dismissUndo()
                            moreLayout = it
                            store.moreLayout = it
                        },
                        onResetSettings = resetSettings,
                    )
                }
            }
        }
    }
}
