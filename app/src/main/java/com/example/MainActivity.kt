package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MonitoringViewModel
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PrismAppTheme
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme
import com.example.ui.theme.resolvePrismColors
import com.example.widget.PrismWidgetRenderer

private const val ROUTE_OVERVIEW = "overview"
private const val ROUTE_ACTIVITY = "activity"
private const val ROUTE_SETTINGS = "settings"

private data class PrismNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PrismDestinations = listOf(
    PrismNavDestination(
        route = ROUTE_OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_overview"
    ),
    PrismNavDestination(
        route = ROUTE_ACTIVITY,
        labelRes = R.string.nav_activity,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        testTag = "nav_activity"
    ),
    PrismNavDestination(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {

    private val viewModel: MonitoringViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleWidgetDeepLink(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolvedColors = resolvePrismColors(uiState.appPreferences.themeMode, systemDark)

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

            // Lifecycle-aware sampling: active while visible, paused immediately when backgrounded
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

            PrismAppTheme(themeMode = uiState.appPreferences.themeMode) {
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
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val colors = PrismTheme.colors

    val navigateTo: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(uiState.focusedSection) {
        val target = uiState.focusedSection ?: return@LaunchedEffect
        if (target == "activity") {
            navigateTo(ROUTE_ACTIVITY)
            viewModel.setFocusedSection(null)
        } else if (target == "settings") {
            navigateTo(ROUTE_SETTINGS)
            viewModel.setFocusedSection(null)
        } else {
            navigateTo(ROUTE_OVERVIEW)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Scaffold(
                containerColor = colors.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = colors.cardBackground,
                        contentColor = colors.primaryText
                    ) {
                        PrismDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = PrismTextStyles.microMono
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.memoryAccent,
                                    selectedTextColor = colors.memoryAccent,
                                    indicatorColor = colors.memoryAccent.copy(alpha = 0.14f),
                                    unselectedIconColor = colors.secondaryText,
                                    unselectedTextColor = colors.secondaryText
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = colors.cardBorder, thickness = 1.dp)
                    Box(modifier = Modifier.weight(1f)) {
                        PrismNavHost(
                            navController = navController,
                            viewModel = viewModel
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = colors.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = colors.cardBackground,
                            contentColor = colors.primaryText,
                            tonalElevation = 0.dp
                        ) {
                            PrismDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = PrismTextStyles.microMono
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.memoryAccent,
                                        selectedTextColor = colors.memoryAccent,
                                        indicatorColor = colors.memoryAccent.copy(alpha = 0.14f),
                                        unselectedIconColor = colors.secondaryText,
                                        unselectedTextColor = colors.secondaryText,
                                        disabledIconColor = Color.Transparent,
                                        disabledTextColor = Color.Transparent
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    PrismNavHost(
                        navController = navController,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun PrismNavHost(
    navController: androidx.navigation.NavHostController,
    viewModel: MonitoringViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ROUTE_OVERVIEW
    ) {
        composable(ROUTE_OVERVIEW) {
            OverviewScreen(
                snapshot = uiState.snapshot,
                isRefreshing = uiState.isRefreshing,
                focusedSection = uiState.focusedSection,
                onRefresh = { viewModel.refreshNow(persistHistory = true) },
                onSectionFocusedHandled = { viewModel.setFocusedSection(null) }
            )
        }
        composable(ROUTE_ACTIVITY) {
            ActivityScreen(
                appUsage = uiState.appUsage,
                sortOrder = uiState.sortOrder,
                historySamples = uiState.historySamples,
                onSortChange = viewModel::setSortOrder,
                onRefreshUsage = viewModel::refreshAppUsage,
                onClearHistory = viewModel::clearHistory
            )
        }
        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                snapshot = uiState.snapshot,
                appPreferences = uiState.appPreferences,
                widgetConfigs = uiState.widgetConfigs,
                hasUsagePermission = uiState.appUsage?.hasUsagePermission == true,
                onThemeChange = viewModel::setThemeMode,
                onSamplingIntervalChange = viewModel::setDashboardSamplingSeconds,
                onSaveWidgetConfig = viewModel::saveWidgetConfigAndRefresh,
                onRefreshAllWidgets = viewModel::refreshAllWidgets
            )
        }
    }
}
