package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MonitoringViewModel
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.GlassNavItem
import com.example.ui.components.GlassNavigationBar
import com.example.ui.components.GlassNavigationRail
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PrismAppTheme
import com.example.ui.theme.PrismTheme
import com.example.ui.theme.resolvePrismColors
import com.example.widget.PrismWidgetRenderer
import com.example.widget.WidgetUpdateWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: MonitoringViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleWidgetDeepLink(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val prefs = uiState.appPreferences
            val systemDark = isSystemInDarkTheme()
            val resolvedColors = resolvePrismColors(
                themeMode = prefs.themeMode,
                systemDark = systemDark,
                context = applicationContext,
                dynamicColor = prefs.dynamicColor
            )

            // Register crisp Android 15+ generated widget picker previews once per app launch
            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    WidgetUpdateWorker.registerGeneratedPreviews(applicationContext)
                }
            }

            LaunchedEffect(resolvedColors.isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (resolvedColors.isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (resolvedColors.isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            viewModel.startForegroundSampling()
                            viewModel.refreshAppUsage()
                        }
                        Lifecycle.Event.ON_STOP -> {
                            viewModel.stopForegroundSampling()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    viewModel.stopForegroundSampling()
                }
            }

            PrismAppTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor,
                glassIntensity = prefs.glassIntensity,
                reducedMotion = prefs.reducedMotion,
                hapticFeedback = prefs.hapticFeedback
            ) {
                PrismMainShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetDeepLink(intent)
    }

    private fun handleWidgetDeepLink(intent: Intent?) {
        val section = intent?.getStringExtra(PrismWidgetRenderer.EXTRA_TARGET_SECTION)
        if (!section.isNullOrBlank()) {
            viewModel.setFocusedSection(section)
        }
    }
}

@Composable
private fun PrismMainShell(viewModel: MonitoringViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val motion = PrismTheme.motion
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Preserve scroll positions independently across all three destinations
    val overviewScroll = rememberLazyListState()
    val activityScroll = rememberLazyListState()
    val settingsScroll = rememberLazyListState()

    val navItems = listOf(
        GlassNavItem(
            route = "overview",
            label = stringResource(R.string.nav_overview),
            selectedIcon = Icons.Filled.Dashboard,
            unselectedIcon = Icons.Outlined.Dashboard,
            testTag = "nav_overview"
        ),
        GlassNavItem(
            route = "activity",
            label = stringResource(R.string.nav_activity),
            selectedIcon = Icons.Filled.Analytics,
            unselectedIcon = Icons.Outlined.Analytics,
            testTag = "nav_activity"
        ),
        GlassNavItem(
            route = "settings",
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Tune,
            unselectedIcon = Icons.Outlined.Tune,
            testTag = "nav_settings"
        )
    )

    LaunchedEffect(uiState.focusedSection) {
        val target = uiState.focusedSection ?: return@LaunchedEffect
        when (target) {
            "activity" -> {
                selectedTab = 1
                viewModel.setFocusedSection(null)
            }
            "settings" -> {
                selectedTab = 2
                viewModel.setFocusedSection(null)
            }
            else -> selectedTab = 0
        }
    }

    // Full-bleed atmospheric backdrop behind edge-to-edge scrolling content & floating glass pill
    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphericBackdrop()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    GlassNavigationRail(
                        items = navItems,
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it }
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        TabContentHost(
                            selectedTab = selectedTab,
                            transitionMs = motion.screenTransitionMs,
                            overviewScroll = overviewScroll,
                            activityScroll = activityScroll,
                            settingsScroll = settingsScroll,
                            bottomPadding = 24.dp,
                            viewModel = viewModel
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Content scrolls edge-to-edge underneath the floating glass navigation pill
                    TabContentHost(
                        selectedTab = selectedTab,
                        transitionMs = motion.screenTransitionMs,
                        overviewScroll = overviewScroll,
                        activityScroll = activityScroll,
                        settingsScroll = settingsScroll,
                        bottomPadding = 112.dp,
                        viewModel = viewModel
                    )

                    GlassNavigationBar(
                        items = navItems,
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContentHost(
    selectedTab: Int,
    transitionMs: Int,
    overviewScroll: androidx.compose.foundation.lazy.LazyListState,
    activityScroll: androidx.compose.foundation.lazy.LazyListState,
    settingsScroll: androidx.compose.foundation.lazy.LazyListState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    viewModel: MonitoringViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (fadeIn(tween(transitionMs)) + slideInHorizontally(tween(transitionMs)) { dir * it / 14 }) togetherWith
                (fadeOut(tween((transitionMs * 0.72f).toInt())) + slideOutHorizontally(tween((transitionMs * 0.72f).toInt())) { -dir * it / 14 })
        },
        label = "prism_tab_content"
    ) { tabIndex ->
        when (tabIndex) {
            0 -> OverviewScreen(
                snapshot = uiState.snapshot,
                isRefreshing = uiState.isRefreshing,
                focusedSection = uiState.focusedSection,
                onRefresh = { viewModel.refreshNow(persistHistory = true) },
                onSectionFocusedHandled = { viewModel.setFocusedSection(null) },
                listState = overviewScroll,
                bottomContentPadding = bottomPadding
            )
            1 -> ActivityScreen(
                appUsage = uiState.appUsage,
                sortOrder = uiState.sortOrder,
                historySamples = uiState.historySamples,
                onSortChange = viewModel::setSortOrder,
                onRefreshUsage = viewModel::refreshAppUsage,
                onClearHistory = viewModel::clearHistory,
                listState = activityScroll,
                bottomContentPadding = bottomPadding
            )
            else -> SettingsScreen(
                snapshot = uiState.snapshot,
                appPreferences = uiState.appPreferences,
                widgetConfigs = uiState.widgetConfigs,
                hasUsagePermission = uiState.appUsage?.hasUsagePermission == true,
                onThemeChange = viewModel::setThemeMode,
                onDynamicColorChange = viewModel::setDynamicColor,
                onGlassIntensityChange = viewModel::setGlassIntensity,
                onReducedMotionChange = viewModel::setReducedMotion,
                onHapticFeedbackChange = viewModel::setHapticFeedback,
                onSamplingIntervalChange = viewModel::setDashboardSamplingSeconds,
                onSaveWidgetConfig = viewModel::saveWidgetConfigAndRefresh,
                onRefreshAllWidgets = viewModel::refreshAllWidgets,
                listState = settingsScroll,
                bottomContentPadding = bottomPadding
            )
        }
    }
}
