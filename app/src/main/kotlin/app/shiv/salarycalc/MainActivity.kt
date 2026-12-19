package app.shiv.salarycalc

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.components.TooltipIconButton
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.screens.CompareScreen
import app.shiv.salarycalc.ui.screens.SalaryScreen
import app.shiv.salarycalc.ui.screens.SettingsScreen
import app.shiv.salarycalc.ui.screens.TaxScreen
import app.shiv.salarycalc.ui.state.rememberCalculatorState
import app.shiv.salarycalc.ui.theme.SalaryCalcTheme
import app.shiv.salarycalc.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {

    private var blockScreenshots = false
    private var inBackground = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = SettingsStore(this)
        blockScreenshots = store.blockScreenshots

        // Android 13+: keep salary/tax figures out of the app-switcher preview without
        // blocking deliberate in-app screenshots (issue #46).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        }
        applyScreenshotFlags()

        setContent {
            var themeMode by remember { mutableStateOf(store.themeMode) }
            var dynamicColor by remember { mutableStateOf(store.dynamicColor) }
            var blockCapture by remember { mutableStateOf(store.blockScreenshots) }
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SalaryCalcTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppScaffold(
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
                        blockScreenshots = blockCapture,
                        onBlockScreenshotsChange = { enabled ->
                            blockCapture = enabled
                            blockScreenshots = enabled
                            store.blockScreenshots = enabled
                            applyScreenshotFlags()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        inBackground = false
        applyScreenshotFlags()
    }

    override fun onPause() {
        // Android 12 and below have no "hide in Recents only" API, so fall back to
        // FLAG_SECURE while the app is in the background. It is cleared in onResume
        // unless the user opted into Block screenshots.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            inBackground = true
            applyScreenshotFlags()
        }
        super.onPause()
    }

    private fun applyScreenshotFlags() {
        val secure = blockScreenshots ||
            (inBackground && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
        if (secure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

private data class Tab(@StringRes val titleRes: Int, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffold(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    blockScreenshots: Boolean,
    onBlockScreenshotsChange: (Boolean) -> Unit
) {
    val tabs = remember {
        listOf(
            Tab(R.string.tab_salary, Icons.Filled.AccountBalanceWallet),
            Tab(R.string.tab_tax, Icons.AutoMirrored.Filled.ReceiptLong),
            Tab(R.string.tab_compare, Icons.Filled.CompareArrows)
        )
    }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    // In-memory only (saved-instance-state at most): shared inputs for both calculator tabs.
    val calculatorState = rememberCalculatorState()
    // Keeps each tab's rememberSaveable UI state (scroll position, expanded cards) per tab.
    val tabStateHolder = rememberSaveableStateHolder()
    val resetLabel = stringResource(R.string.tooltip_reset_inputs)
    val settingsLabel = stringResource(R.string.tooltip_settings)
    val backLabel = stringResource(R.string.tooltip_back)
    // One collapsing state per destination (issue #84): each screen opens with the large
    // title banner and returns to its own scroll-matched height when revisited.
    val salaryTopBarBehavior = rememberCollapsingTopBarBehavior()
    val taxTopBarBehavior = rememberCollapsingTopBarBehavior()
    val compareTopBarBehavior = rememberCollapsingTopBarBehavior()
    val settingsTopBarBehavior = rememberCollapsingTopBarBehavior()
    val scrollBehavior = when {
        showSettings -> settingsTopBarBehavior
        selected == 0 -> salaryTopBarBehavior
        selected == 1 -> taxTopBarBehavior
        else -> compareTopBarBehavior
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (showSettings) R.string.settings_title
                            else tabs[selected].titleRes
                        )
                    )
                },
                navigationIcon = {
                    if (showSettings) {
                        TooltipIconButton(
                            tooltip = backLabel,
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = backLabel,
                            onClick = { showSettings = false },
                            showBelow = true
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    if (!showSettings) {
                        if (selected == 0 || selected == 1) {
                            TooltipIconButton(
                                tooltip = resetLabel,
                                icon = Icons.Filled.RestartAlt,
                                contentDescription = resetLabel,
                                onClick = { calculatorState.reset() },
                                showBelow = true
                            )
                        }
                        TooltipIconButton(
                            tooltip = settingsLabel,
                            icon = Icons.Filled.Settings,
                            contentDescription = settingsLabel,
                            onClick = { showSettings = true },
                            showBelow = true
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    val hapticSelect = rememberHapticClick {
                        selected = index
                        showSettings = false
                    }
                    val title = stringResource(tab.titleRes)
                    NavigationBarItem(
                        selected = !showSettings && selected == index,
                        onClick = hapticSelect,
                        icon = { Icon(tab.icon, contentDescription = title) },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        tabStateHolder.SaveableStateProvider(if (showSettings) "settings" else selected) {
            if (showSettings) {
                SettingsScreen(
                    modifier = contentModifier,
                    themeMode = themeMode,
                    onThemeChange = onThemeChange,
                    dynamicColor = dynamicColor,
                    onDynamicColorChange = onDynamicColorChange,
                    blockScreenshots = blockScreenshots,
                    onBlockScreenshotsChange = onBlockScreenshotsChange
                )
            } else {
                when (selected) {
                    0 -> SalaryScreen(calculatorState, contentModifier)
                    1 -> TaxScreen(calculatorState, contentModifier)
                    else -> CompareScreen(contentModifier)
                }
            }
        }
    }
}

/**
 * Large title banner that collapses smoothly to the compact bar as content scrolls down
 * and expands again when the scroll returns to the top (issue #84).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberCollapsingTopBarBehavior(): TopAppBarScrollBehavior {
    val state = rememberTopAppBarState()
    return TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
}
