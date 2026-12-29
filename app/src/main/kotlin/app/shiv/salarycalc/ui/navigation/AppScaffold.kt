// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.navigation

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.ui.components.CompactDropdownSelector
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.feature.compare.CompareScreen
import app.shiv.salarycalc.ui.feature.more.MoreRoute
import app.shiv.salarycalc.ui.feature.more.MoreScreen
import app.shiv.salarycalc.ui.feature.salary.SalaryScreen
import app.shiv.salarycalc.ui.feature.tax.TaxScreen
import app.shiv.salarycalc.ui.state.rememberCalculatorState
import app.shiv.salarycalc.ui.theme.ThemeMode

private data class Tab(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
)

private val MoreRouteSaver =
    Saver<MoreRoute, String>(
        save = { it.name },
        restore = { runCatching { MoreRoute.valueOf(it) }.getOrNull() ?: MoreRoute.ROOT },
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppScaffold(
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
                Tab(R.string.tab_more, Icons.Filled.MoreHoriz),
            )
        }
    var selected by rememberSaveable { mutableIntStateOf(requestedTab ?: 0) }
    // ROOT means no More sub-page overlay is open; any other route slides in over the More tab.
    var moreRoute by rememberSaveable(stateSaver = MoreRouteSaver) { mutableStateOf(MoreRoute.ROOT) }

    // A shortcut opens its tab on cold start and again whenever one is tapped while
    // the app is already running (onNewIntent). It also closes any More sub-page.
    LaunchedEffect(requestedTab) {
        val tab = requestedTab ?: return@LaunchedEffect
        selected = tab
        moreRoute = MoreRoute.ROOT
        onRequestedTabHandled()
    }
    // In-memory only (saved-instance-state at most): shared inputs for both calculator tabs.
    val calculatorState = rememberCalculatorState()
    // Keeps each tab's rememberSaveable UI state (scroll position, expanded cards) per tab.
    val tabStateHolder = rememberSaveableStateHolder()
    val backLabel = stringResource(R.string.tooltip_back)
    // One collapsing state per destination (issue #84): each screen opens with the large
    // title banner and returns to its own scroll-matched height when revisited.
    val salaryTopBarBehavior = rememberCollapsingTopBarBehavior()
    val taxTopBarBehavior = rememberCollapsingTopBarBehavior()
    val compareTopBarBehavior = rememberCollapsingTopBarBehavior()
    val moreTopBarBehavior = rememberCollapsingTopBarBehavior()
    val scrollBehavior =
        when (selected) {
            0 -> salaryTopBarBehavior
            1 -> taxTopBarBehavior
            2 -> compareTopBarBehavior
            else -> moreTopBarBehavior
        }

    // Flat navigation inside More (#243, #264): Back from any sub-page returns to More home.
    BackHandler(enabled = moreRoute != MoreRoute.ROOT) {
        moreRoute = MoreRoute.ROOT
    }

    val moreScreen: @Composable (Modifier) -> Unit = { screenModifier ->
        MoreScreen(
            route = MoreRoute.ROOT,
            state = calculatorState,
            modifier = screenModifier,
            onOpenEntry = { moreRoute = it },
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
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { index, tab ->
                        val hapticSelect =
                            rememberHapticClick {
                                selected = index
                                moreRoute = MoreRoute.ROOT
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
                // The selected tab stays composed underneath More sub-pages so inputs,
                // scroll position and expanded cards survive the slide transition (#98).
                tabStateHolder.SaveableStateProvider(selected) {
                    when (selected) {
                        0 -> SalaryScreen(calculatorState, Modifier.fillMaxSize())
                        1 -> TaxScreen(calculatorState, Modifier.fillMaxSize())
                        2 -> CompareScreen(calculatorState, Modifier.fillMaxSize())
                        else -> moreScreen(Modifier.fillMaxSize())
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = moreRoute != MoreRoute.ROOT,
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
                // The entire sub-page (collapsing title + body) lives inside AnimatedContent
                // so both slide together as one cohesive unit (#258, like #121 for Settings).
                AnimatedContent(
                    targetState = moreRoute,
                    transitionSpec = {
                        val enter =
                            slideInHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                initialOffsetX = { it },
                            ) + fadeIn(animationSpec = tween(durationMillis = 180))
                        val exit =
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                                targetOffsetX = { -it / 4 },
                            ) + fadeOut(animationSpec = tween(durationMillis = 180))
                        enter togetherWith exit
                    },
                    label = "MoreRoute",
                ) { route ->
                    tabStateHolder.SaveableStateProvider("more:$route") {
                        // One collapsing title state per destination (issue #84).
                        val routeTopBarBehavior = rememberCollapsingTopBarBehavior()
                        Scaffold(
                            modifier =
                                Modifier.nestedScroll(
                                    routeTopBarBehavior.nestedScrollConnection,
                                ),
                            topBar = {
                                CollapsingTitleTopBar(
                                    title = stringResource(route.titleRes),
                                    showBack = true,
                                    backLabel = backLabel,
                                    onBack = { moreRoute = MoreRoute.ROOT },
                                    scrollBehavior = routeTopBarBehavior,
                                    actions = {},
                                )
                            },
                        ) { morePadding ->
                            MoreScreen(
                                route = route,
                                state = calculatorState,
                                modifier =
                                    Modifier
                                        .padding(morePadding)
                                        .fillMaxSize(),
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
                    }
                }
            }
        }
    }
}
