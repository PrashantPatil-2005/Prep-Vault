package com.prashant.prepvault.ui

import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.notify.DeepLink
import com.prashant.prepvault.ui.profile.ProfileScreen
import com.prashant.prepvault.ui.components.RequestNotificationPermission
import com.prashant.prepvault.ui.dsa.DsaScreen
import com.prashant.prepvault.ui.dsa.DsaTab
import com.prashant.prepvault.ui.settings.DebugNotificationsScreen
import com.prashant.prepvault.ui.settings.SettingsScreen
import com.prashant.prepvault.ui.home.HomeScreen
import com.prashant.prepvault.ui.interviews.ApplicationDetailScreen
import com.prashant.prepvault.ui.interviews.ApplicationEditScreen
import com.prashant.prepvault.ui.interviews.ApplicationsScreen
import com.prashant.prepvault.ui.library.LibraryScreen
import com.prashant.prepvault.ui.library.QuickAddScreen
import com.prashant.prepvault.ui.library.SubjectScreen
import com.prashant.prepvault.ui.library.TopicDetailScreen
import com.prashant.prepvault.ui.library.TopicEditScreen
import com.prashant.prepvault.ui.revise.ReviseScreen
import com.prashant.prepvault.ui.search.SearchScreen
import com.prashant.prepvault.ui.revise.ReviseSessionScreen
import com.prashant.prepvault.ui.revise.ReviseSource
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

// Type-safe routes (Navigation Compose + kotlinx-serialization).
@Serializable data object HomeRoute
@Serializable data object LibraryRoute
/** tab = DsaTab.*, so the DSA notification can open straight on Due. */
@Serializable data class DsaRoute(val tab: Int = DsaTab.ALL)
@Serializable data object InterviewsRoute
@Serializable data object ReviseRoute

@Serializable data class SubjectRoute(val subjectId: Long)
/** topicId = 0 means "new topic". */
@Serializable data class TopicEditRoute(val subjectId: Long, val topicId: Long = 0)
@Serializable data class TopicRoute(val topicId: Long)
/** applicationId = 0 means "new application". */
@Serializable data class ApplicationEditRoute(val applicationId: Long = 0)
@Serializable data class ApplicationRoute(val applicationId: Long)
/** Full-screen card pager. source = ReviseSource.*; id is the subject or application id (0 for due). */
@Serializable data class ReviseSessionRoute(val source: String, val id: Long = 0, val deep: Boolean = false)
@Serializable data object DebugNotificationsRoute
@Serializable data object SettingsRoute
@Serializable data object ProfileRoute
@Serializable data class QuickAddRoute(val subjectId: Long)
@Serializable data object SearchRoute

private enum class Tab(
    val label: String,
    val icon: ImageVector,
    val route: Any,
    /** Routes that highlight this tab: the tab root plus the screens opened from it. */
    val routeClasses: List<KClass<*>>,
) {
    Home("Home", Icons.Filled.Home, HomeRoute, listOf(HomeRoute::class, SettingsRoute::class, ProfileRoute::class, SearchRoute::class)),
    Library(
        "Library", Icons.AutoMirrored.Filled.LibraryBooks, LibraryRoute,
        listOf(LibraryRoute::class, SubjectRoute::class, TopicEditRoute::class, TopicRoute::class, QuickAddRoute::class),
    ),
    Dsa("DSA", Icons.Filled.Code, DsaRoute(), listOf(DsaRoute::class)),
    Interviews(
        "Interviews", Icons.Filled.Event, InterviewsRoute,
        listOf(InterviewsRoute::class, ApplicationRoute::class, ApplicationEditRoute::class),
    ),
    Revise("Revise", Icons.Filled.Bolt, ReviseRoute, listOf(ReviseRoute::class, DebugNotificationsRoute::class)),
}

private fun NavDestination.tab(): Tab? = Tab.entries.firstOrNull { tab -> tab.routeClasses.any { hasRoute(it) } }

private fun DeepLink.toRoute(): Any? = when (destination) {
    DeepLink.HOME -> HomeRoute
    DeepLink.SETTINGS -> SettingsRoute
    DeepLink.TOPIC -> if (id != 0L) TopicRoute(id) else LibraryRoute
    DeepLink.SUBJECT -> SubjectRoute(id)
    DeepLink.APPLICATION -> ApplicationRoute(id)
    DeepLink.DSA_DUE -> DsaRoute(DsaTab.DUE)
    DeepLink.REVISE_APPLICATION -> ReviseSessionRoute(ReviseSource.APPLICATION, id)
    else -> null
}

@Composable
fun PrepVaultNavHost(deepLink: DeepLink? = null, onDeepLinkHandled: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = backStackEntry?.destination?.tab()
    val fullScreen = backStackEntry?.destination?.hasRoute(ReviseSessionRoute::class) == true

    RequestNotificationPermission()

    // Notification tap: open the target on top of Home, so Back returns to Home.
    LaunchedEffect(deepLink) {
        val route = deepLink?.toRoute() ?: return@LaunchedEffect
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id)
            launchSingleTop = true
        }
        onDeepLinkHandled()
    }

    Scaffold(
        bottomBar = {
            if (!fullScreen) NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == currentTab,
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
            // Consume the insets so nested Scaffolds don't pad for the status/nav bars twice.
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onReviseApplication = { navController.navigate(ReviseSessionRoute(ReviseSource.APPLICATION, it)) },
                    onOpenApplication = { navController.navigate(ApplicationRoute(it)) },
                    onReviseDue = { navController.navigate(ReviseSessionRoute(ReviseSource.DUE)) },
                    onOpenDsaDue = { navController.navigate(DsaRoute(DsaTab.DUE)) },
                    onOpenTopic = { navController.navigate(TopicRoute(it)) },
                    onOpenSubject = { navController.navigate(SubjectRoute(it)) },
                    onSettings = { navController.navigate(SettingsRoute) },
                    onSearch = { navController.navigate(SearchRoute) },
                    onReviseWeak = { navController.navigate(ReviseSessionRoute(ReviseSource.WEAK)) },
                    onOpenDsa = { navController.navigate(DsaRoute()) },
                )
            }
            composable<SearchRoute> {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSubject = { navController.navigate(SubjectRoute(it)) },
                    onOpenTopic = { navController.navigate(TopicRoute(it)) },
                    onOpenApplication = { navController.navigate(ApplicationRoute(it)) },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onDebug = { navController.navigate(DebugNotificationsRoute) },
                    onProfile = { navController.navigate(ProfileRoute) },
                )
            }
            composable<ProfileRoute> {
                val app = LocalContext.current.applicationContext as PrepVaultApp
                val store = app.container.profileStore
                ProfileScreen(
                    initial = store.current,
                    onSave = { store.save(it); navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<LibraryRoute> {
                LibraryScreen(
                    onOpenSubject = { navController.navigate(SubjectRoute(it)) },
                    onSearch = { navController.navigate(SearchRoute) },
                )
            }
            composable<SubjectRoute> { entry ->
                val route = entry.toRoute<SubjectRoute>()
                SubjectScreen(
                    subjectId = route.subjectId,
                    onBack = { navController.popBackStack() },
                    onAddTopic = { navController.navigate(TopicEditRoute(route.subjectId)) },
                    onOpenTopic = { navController.navigate(TopicRoute(it)) },
                    onQuickAdd = { navController.navigate(QuickAddRoute(route.subjectId)) },
                )
            }
            composable<QuickAddRoute> { entry ->
                QuickAddScreen(
                    subjectId = entry.toRoute<QuickAddRoute>().subjectId,
                    onDone = { navController.popBackStack() },
                )
            }
            composable<TopicEditRoute> { entry ->
                val route = entry.toRoute<TopicEditRoute>()
                TopicEditScreen(
                    subjectId = route.subjectId,
                    topicId = route.topicId,
                    onDone = { navController.popBackStack() },
                )
            }
            composable<TopicRoute> { entry ->
                val route = entry.toRoute<TopicRoute>()
                TopicDetailScreen(
                    topicId = route.topicId,
                    onBack = { navController.popBackStack() },
                    onEdit = { subjectId, topicId -> navController.navigate(TopicEditRoute(subjectId, topicId)) },
                )
            }
            composable<DsaRoute> { entry -> DsaScreen(initialTab = entry.toRoute<DsaRoute>().tab) }
            composable<InterviewsRoute> {
                ApplicationsScreen(
                    onAdd = { navController.navigate(ApplicationEditRoute()) },
                    onOpen = { navController.navigate(ApplicationRoute(it)) },
                )
            }
            composable<ApplicationEditRoute> { entry ->
                ApplicationEditScreen(
                    applicationId = entry.toRoute<ApplicationEditRoute>().applicationId,
                    onBack = { navController.popBackStack() },
                    onSaved = { id, isNew ->
                        if (isNew) {
                            // New application: replace the form with its detail screen.
                            navController.navigate(ApplicationRoute(id)) {
                                popUpTo<ApplicationEditRoute> { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                )
            }
            composable<ApplicationRoute> { entry ->
                ApplicationDetailScreen(
                    applicationId = entry.toRoute<ApplicationRoute>().applicationId,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(ApplicationEditRoute(it)) },
                    onRevise = { navController.navigate(ReviseSessionRoute(ReviseSource.APPLICATION, it)) },
                )
            }
            composable<ReviseSessionRoute> { entry ->
                val route = entry.toRoute<ReviseSessionRoute>()
                ReviseSessionScreen(
                    source = route.source,
                    id = route.id,
                    deep = route.deep,
                    onClose = { navController.popBackStack() },
                )
            }
            composable<ReviseRoute> {
                ReviseScreen(
                    onStart = { source, id, deep -> navController.navigate(ReviseSessionRoute(source, id, deep)) },
                    onDebug = { navController.navigate(DebugNotificationsRoute) },
                )
            }
            composable<DebugNotificationsRoute> {
                DebugNotificationsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
