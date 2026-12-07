package com.dailyrunner.drivertracker.ui

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dailyrunner.drivertracker.DailyRunnerApp
import com.dailyrunner.drivertracker.ui.screens.DashboardScreen
import com.dailyrunner.drivertracker.ui.screens.HistoryScreen
import com.dailyrunner.drivertracker.ui.screens.LockScreen
import com.dailyrunner.drivertracker.ui.screens.SettingsScreen
import com.dailyrunner.drivertracker.ui.screens.WeeklyChequesScreen
import com.dailyrunner.drivertracker.ui.theme.DailyRunnerTheme
import com.dailyrunner.drivertracker.ui.viewmodel.DashboardViewModel
import com.dailyrunner.drivertracker.ui.viewmodel.HistoryViewModel
import com.dailyrunner.drivertracker.ui.viewmodel.SettingsViewModel
import com.dailyrunner.drivertracker.ui.viewmodel.WeeklyChequesViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Home", Icons.Default.Home)
    object Cheques : Screen("cheques", "Payments", Icons.Default.AttachMoney)
    object History : Screen("history", "History", Icons.Default.Receipt)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    private var isUnlocked by mutableStateOf(true)
    private var backgroundedAtMs: Long = 0L

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("is_unlocked", isUnlocked)
    }

    override fun onStop() {
        super.onStop()
        backgroundedAtMs = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        val repository = (application as DailyRunnerApp).repository
        if (backgroundedAtMs > 0L &&
            repository.isAppLockActive() &&
            SystemClock.elapsedRealtime() - backgroundedAtMs > 30_000L
        ) {
            isUnlocked = false
        }
        backgroundedAtMs = 0L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val app = application as DailyRunnerApp
        val repository = app.repository
        isUnlocked = if (savedInstanceState != null) {
            savedInstanceState.getBoolean("is_unlocked", !repository.isAppLockActive())
        } else {
            !repository.isAppLockActive()
        }

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(repository)
            )
            val settingsUiState by settingsViewModel.uiState.collectAsState()

            val isDark = when (settingsUiState.themeMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            DailyRunnerTheme(themeMode = settingsUiState.themeMode, fontSize = settingsUiState.fontSize) {
                if (!isUnlocked && repository.isAppLockActive()) {
                    LockScreen(
                        driverName = settingsUiState.driverName,
                        biometricEnabled = settingsUiState.biometricEnabled,
                        onVerifyPin = { pin -> repository.verifyPin(pin) },
                        onUnlockSuccess = { isUnlocked = true }
                    )
                } else {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }

                val dashboardViewModel: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.Factory(repository)
                )
                val weeklyChequesViewModel: WeeklyChequesViewModel = viewModel(
                    factory = WeeklyChequesViewModel.Factory(repository)
                )
                val historyViewModel: HistoryViewModel = viewModel(
                    factory = HistoryViewModel.Factory(repository)
                )

                val items = listOf(
                    Screen.Dashboard,
                    Screen.Cheques,
                    Screen.History,
                    Screen.Settings
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentRoute = navBackStackEntry?.destination?.route

                            items.forEach { screen ->
                                NavigationBarItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = {
                                        Text(
                                            text = screen.title,
                                            fontWeight = if (currentRoute == screen.route) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    selected = currentRoute == screen.route,
                                    onClick = {
                                        if (currentRoute != screen.route) {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier.padding(innerPadding),
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                        popExitTransition = { fadeOut(animationSpec = tween(180)) }
                    ) {
                        composable(Screen.Dashboard.route) {
                            DashboardScreen(
                                viewModel = dashboardViewModel,
                                snackbarHostState = snackbarHostState
                            )
                        }
                        composable(Screen.Cheques.route) {
                            WeeklyChequesScreen(
                                viewModel = weeklyChequesViewModel,
                                snackbarHostState = snackbarHostState,
                                onNavigateToDashboard = {
                                    navController.navigate(Screen.Dashboard.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable(Screen.History.route) {
                            HistoryScreen(
                                viewModel = historyViewModel,
                                snackbarHostState = snackbarHostState
                            )
                        }
                        composable(Screen.Settings.route) {
                            SettingsScreen(
                                viewModel = settingsViewModel,
                                snackbarHostState = snackbarHostState,
                                onLockAppNow = { isUnlocked = false }
                            )
                        }
                    }
                }
                }
            }
        }
    }
}
