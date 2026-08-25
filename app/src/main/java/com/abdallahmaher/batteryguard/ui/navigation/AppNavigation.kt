package com.abdallahmaher.batteryguard.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.abdallahmaher.batteryguard.ui.screens.*

sealed class Screen(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Home : Screen("home", "الرئيسية", Icons.Filled.Home)
    object BackgroundApps : Screen("background_apps", "الخلفية", Icons.Filled.Apps)
    object BatteryUsage : Screen("battery_usage", "الاستهلاك", Icons.Filled.BatteryChargingFull)
    object Sessions : Screen("sessions", "الجلسات", Icons.Filled.PowerOff)
    object Temperature : Screen("temperature", "الحرارة", Icons.Filled.Thermostat)
}

private val bottomItems = listOf(
    Screen.Home, Screen.BackgroundApps, Screen.BatteryUsage, Screen.Sessions, Screen.Temperature
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomItems.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onOpenBackgroundApps = { navController.navigate(Screen.BackgroundApps.route) },
                    onOpenBatteryUsage = { navController.navigate(Screen.BatteryUsage.route) },
                    onOpenSessions = { navController.navigate(Screen.Sessions.route) },
                    onOpenTemperature = { navController.navigate(Screen.Temperature.route) }
                )
            }
            composable(Screen.BackgroundApps.route) { BackgroundAppsScreen() }
            composable(Screen.BatteryUsage.route) { BatteryUsageScreen() }
            composable(Screen.Sessions.route) { BatterySessionsScreen() }
            composable(Screen.Temperature.route) { TemperatureScreen() }
        }
    }
}
