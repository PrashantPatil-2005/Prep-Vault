package com.prashant.prepvault.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.prashant.prepvault.ui.dsa.DsaScreen
import com.prashant.prepvault.ui.home.HomeScreen
import com.prashant.prepvault.ui.interviews.InterviewsScreen
import com.prashant.prepvault.ui.library.LibraryScreen
import com.prashant.prepvault.ui.revise.ReviseScreen
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

// Type-safe routes (Navigation Compose + kotlinx-serialization).
@Serializable data object HomeRoute
@Serializable data object LibraryRoute
@Serializable data object DsaRoute
@Serializable data object InterviewsRoute
@Serializable data object ReviseRoute

private enum class Tab(
    val label: String,
    val icon: ImageVector,
    val route: Any,
    val routeClass: KClass<*>,
) {
    Home("Home", Icons.Filled.Home, HomeRoute, HomeRoute::class),
    Library("Library", Icons.AutoMirrored.Filled.LibraryBooks, LibraryRoute, LibraryRoute::class),
    Dsa("DSA", Icons.Filled.Code, DsaRoute, DsaRoute::class),
    Interviews("Interviews", Icons.Filled.Event, InterviewsRoute, InterviewsRoute::class),
    Revise("Revise", Icons.Filled.Bolt, ReviseRoute, ReviseRoute::class),
}

@Composable
fun PrepVaultNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<HomeRoute> { HomeScreen() }
            composable<LibraryRoute> { LibraryScreen() }
            composable<DsaRoute> { DsaScreen() }
            composable<InterviewsRoute> { InterviewsScreen() }
            composable<ReviseRoute> { ReviseScreen() }
        }
    }
}
