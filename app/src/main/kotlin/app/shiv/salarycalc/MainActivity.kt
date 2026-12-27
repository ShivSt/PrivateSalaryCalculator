// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.components.CompactDropdownSelector
import app.shiv.salarycalc.ui.components.LocalHapticsEnabled
import app.shiv.salarycalc.ui.components.TopBarTooltipIconButton
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.screens.CompareScreen
import app.shiv.salarycalc.ui.screens.SalaryScreen
import app.shiv.salarycalc.ui.screens.SettingsRoute
import app.shiv.salarycalc.ui.screens.SettingsScreen
import app.shiv.salarycalc.ui.screens.TaxScreen
import app.shiv.salarycalc.ui.state.rememberCalculatorState
import app.shiv.salarycalc.ui.theme.SalaryCalcTheme
import app.shiv.salarycalc.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    private var blockScreenshots = false
    private var inBackground = false

    // Tab requested by a launcher shortcut; the UI opens it and clears it again.
    private var requestedTab by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = SettingsStore(this)
        blockScreenshots = store.blockScreenshots

        // Only a fresh launch should jump to a shortcut tab. After a configuration
        // change or process restore, rememberSaveable keeps the tab the user was on.
        if (savedInstanceState == null) {
            requestedTab = intent.requestedTabIndex()
        }

        // Android 13+: keep salary/tax figures out of the app-switcher preview without
        // blocking deliberate in-app screenshots (issue #46).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        }
        applyScreenshotFlags()

        setContent {
            var themeMode by remember { mutableStateOf(store.themeMode) }
            var dynamicColor by remember { mutableStateOf(store.dynamicColor) }
            var hapticsEnabled by remember { mutableStateOf(store.hapticFeedback) }
            var blockCapture by remember { mutableStateOf(store.blockScreenshots) }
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
                            onRequestedTabHandled = { requestedTab = null },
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
                                blockScreenshots = enabled
                                store.blockScreenshots = enabled
                                applyScreenshotFlags()
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        inBackground = false
        applyScreenshotFlags()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The activity is reused (singleTop), so a shortcut tapped while the app is
        // already running arrives here instead of in onCreate.
        setIntent(intent)
        requestedTab = intent.requestedTabIndex()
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
        val secure =
            blockScreenshots ||
                (inBackground && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
        if (secure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

private data class Tab(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
)

/** Launcher-shortcut intent contract, shared with `res/xml/shortcuts.xml` (#107). */
private const val ACTION_OPEN_TAB = "app.shiv.salarycalc.action.OPEN_TAB"
private const val EXTRA_TAB_INDEX = "app.shiv.salarycalc.extra.TAB_INDEX"

/**
 * Tab requested by a launcher shortcut (0 Salary, 1 Income Tax, 2 Compare), or null
 * for a normal launch. The shortcut XML sends the index as an extra, and Android may
 * deliver it as an int or a string, so both are accepted. `Bundle` has no typed getter
 * for that, so the API 33 deprecation is suppressed locally.
 */
@Suppress("DEPRECATION")
private fun Intent.requestedTabIndex(): Int? {
    if (action != ACTION_OPEN_TAB) return null
    val index =
        when (val value = extras?.get(EXTRA_TAB_INDEX)) {
            is Int -> value
            is String -> value.toIntOrNull()
            else -> null
        }
    return index?.takeIf { it in 0..2 }
}

private val SettingsRouteSaver =
    Saver<SettingsRoute?, String>(
        save = { it?.name },
        restore = { runCatching { SettingsRoute.valueOf(it) }.getOrNull() },
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffold(
    requestedTab: Int?,
    onRequestedTabHandled: () -> Unit,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    hapticFeedback: Boolean,
    onHapticFeedbackChange: (Boolean) -> Unit,
    blockScreenshots: Boolean,
    onBlockScreenshotsChange: (Boolean) -> Unit,
) {
    val tabs =
        remember {
            listOf(
                Tab(R.string.tab_salary, Icons.Filled.AccountBalanceWallet),
                Tab(R.string.tab_tax, Icons.AutoMirrored.Filled.ReceiptLong),
                Tab(R.string.tab_compare, Icons.AutoMirrored.Filled.CompareArrows),
            )
        }
    var selected by rememberSaveable { mutableIntStateOf(requestedTab ?: 0) }
    var settingsRoute by rememberSaveable(stateSaver = SettingsRouteSaver) { mutableStateOf<SettingsRoute?>(null) }

    // A shortcut opens its tab on cold start and again whenever one is tapped while
    // the app is already running (onNewIntent). It also closes Settings.
    LaunchedEffect(requestedTab) {
        val tab = requestedTab ?: return@LaunchedEffect
        selected = tab
        settingsRoute = null
        onRequestedTabHandled()
    }
    // In-memory only (saved-instance-state at most): shared inputs for both calculator tabs.
    val calculatorState = rememberCalculatorState()
    // Keeps each tab's rememberSaveable UI state (scroll position, expanded cards) per tab.
    val tabStateHolder = rememberSaveableStateHolder()
    val settingsLabel = stringResource(R.string.tooltip_settings)
    val backLabel = stringResource(R.string.tooltip_back)
    // One collapsing state per destination (issue #84): each screen opens with the large
    // title banner and returns to its own scroll-matched height when revisited.
    val salaryTopBarBehavior = rememberCollapsingTopBarBehavior()
    val taxTopBarBehavior = rememberCollapsingTopBarBehavior()
    val compareTopBarBehavior = rememberCollapsingTopBarBehavior()
    val settingsTopBarBehavior = rememberCollapsingTopBarBehavior()
    val scrollBehavior =
        when (selected) {
            0 -> salaryTopBarBehavior
            1 -> taxTopBarBehavior
            else -> compareTopBarBehavior
        }

    // Flat Settings navigation (#243): Back from any sub-page returns to Settings home,
    // and Back from Settings home closes the overlay and returns to the selected tab.
    BackHandler(enabled = settingsRoute != null) {
        settingsRoute = if (settingsRoute == SettingsRoute.ROOT) null else SettingsRoute.ROOT
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CollapsingTitleTopBar(
                    title = stringResource(tabs[selected].titleRes),
                    showBack = false,
                    backLabel = backLabel,
                    onBack = {},
                    scrollBehavior = scrollBehavior,
                    actions = {
                        CompactDropdownSelector(
                            options = FinancialYear.entries,
                            selected = calculatorState.fy,
                            onSelected = { calculatorState.fy = it },
                            selectedLabel = { it.shortLabel },
                            optionLabel = {
                                stringResource(R.string.fy_option, it.label, it.assessmentYear)
                            },
                            leadingIcon = Icons.Filled.CalendarMonth,
                            contentDescription =
                                stringResource(
                                    R.string.fy_selector_content_description,
                                    calculatorState.fy.label,
                                ),
                        )
                        TopBarTooltipIconButton(
                            tooltip = settingsLabel,
                            icon = Icons.Filled.Settings,
                            contentDescription = settingsLabel,
                            onClick = { settingsRoute = SettingsRoute.ROOT },
                        )
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { index, tab ->
                        val hapticSelect =
                            rememberHapticClick {
                                selected = index
                                settingsRoute = null
                            }
                        val title = stringResource(tab.titleRes)
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = hapticSelect,
                            icon = { Icon(tab.icon, contentDescription = title) },
                            label = { Text(title) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                // The selected tab stays composed underneath Settings so its inputs, scroll
                // position and expanded cards survive the slide transition (issue #98).
                tabStateHolder.SaveableStateProvider(selected) {
                    when (selected) {
                        0 -> SalaryScreen(calculatorState, Modifier.fillMaxSize())
                        1 -> TaxScreen(calculatorState, Modifier.fillMaxSize())
                        else -> CompareScreen(calculatorState, Modifier.fillMaxSize())
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = settingsRoute != null,
            modifier = Modifier.fillMaxSize(),
            enter =
                slideInHorizontally(
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                    initialOffsetX = { it },
                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
            exit =
                slideOutHorizontally(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                    targetOffsetX = { it },
                ) + fadeOut(animationSpec = tween(durationMillis = 180)),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Scaffold(
                    modifier =
                        Modifier.nestedScroll(
                            settingsTopBarBehavior.nestedScrollConnection,
                        ),
                    topBar = {
                        CollapsingTitleTopBar(
                            title = stringResource(settingsRoute?.titleRes ?: R.string.settings_title),
                            showBack = settingsRoute != SettingsRoute.ROOT,
                            backLabel = backLabel,
                            onBack = { settingsRoute = SettingsRoute.ROOT },
                            scrollBehavior = settingsTopBarBehavior,
                            actions = {},
                        )
                    },
                ) { settingsPadding ->
                    // Sub-pages use the same horizontal enter/exit animation as the Settings
                    // overlay (#243): slide in from the right, slide out to the right on Back.
                    AnimatedContent(
                        targetState = settingsRoute ?: SettingsRoute.ROOT,
                        transitionSpec = {
                            if (targetState == SettingsRoute.ROOT) {
                                (slideInHorizontally(
                                    animationSpec = tween(durationMillis = 180),
                                    initialOffsetX = { -it / 4 },
                                ) + fadeIn(animationSpec = tween(durationMillis = 180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                                        targetOffsetX = { it },
                                    ) + fadeOut(animationSpec = tween(durationMillis = 180)))
                            } else {
                                (slideInHorizontally(
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                    initialOffsetX = { it },
                                ) + fadeIn(animationSpec = tween(durationMillis = 180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                                        targetOffsetX = { -it / 4 },
                                    ) + fadeOut(animationSpec = tween(durationMillis = 180)))
                            }
                        },
                        label = "SettingsRoute",
                    ) { route ->
                        tabStateHolder.SaveableStateProvider("settings:$route") {
                            SettingsScreen(
                                route = route,
                                modifier =
                                    Modifier
                                        .padding(settingsPadding)
                                        .fillMaxSize(),
                                themeMode = themeMode,
                                onThemeChange = onThemeChange,
                                dynamicColor = dynamicColor,
                                onDynamicColorChange = onDynamicColorChange,
                                hapticFeedback = hapticFeedback,
                                onHapticFeedbackChange = onHapticFeedbackChange,
                                blockScreenshots = blockScreenshots,
                                onBlockScreenshotsChange = onBlockScreenshotsChange,
                                onOpenRoute = { settingsRoute = it },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Large title banner that collapses smoothly to the compact bar as content scrolls down
 * and expands again when the scroll returns to the top (issues #84, #95).
 *
 * The title is drawn on the normal screen background (no primary-colored frame) and its
 * size is driven continuously by the scroll offset: it starts at twice the compact title
 * size and shrinks to the compact size instead of snapping between two layouts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberCollapsingTopBarBehavior(): TopAppBarScrollBehavior {
    val state = rememberTopAppBarState()
    return TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
}

private val CompactBarHeight = 64.dp
private val ExpandedBarHeight = 104.dp
private const val EXPANDED_TITLE_SCALE = 2f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollapsingTitleTopBar(
    title: String,
    showBack: Boolean,
    backLabel: String,
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    actions: @Composable RowScope.() -> Unit,
) {
    val density = LocalDensity.current
    val heightOffsetLimit = with(density) { (CompactBarHeight - ExpandedBarHeight).toPx() }
    // Keep the shared scroll behavior's limit in sync with the custom bar heights.
    SideEffect { scrollBehavior.state.heightOffsetLimit = heightOffsetLimit }
    val collapsedFraction =
        if (heightOffsetLimit == 0f) {
            0f
        } else {
            (scrollBehavior.state.heightOffset / heightOffsetLimit).coerceIn(0f, 1f)
        }
    val barHeight = lerp(ExpandedBarHeight, CompactBarHeight, collapsedFraction)
    val compactTitleSp = MaterialTheme.typography.titleLarge.fontSize.value
    val titleSp =
        compactTitleSp *
            (EXPANDED_TITLE_SCALE - collapsedFraction * (EXPANDED_TITLE_SCALE - 1f))
    val titleSize = titleSp.sp
    val titleLineHeight = (titleSp * 1.2f).sp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack) {
                    TopBarTooltipIconButton(
                        tooltip = backLabel,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backLabel,
                        onClick = onBack,
                    )
                }
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = titleSize,
                            lineHeight = titleLineHeight,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(
                                start = if (showBack) 0.dp else 12.dp,
                                end = 8.dp,
                            ),
                )
                actions()
            }
        }
    }
}
