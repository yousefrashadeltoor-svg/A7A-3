package com.dayflow.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dayflow.designsystem.DayflowTheme
import com.dayflow.feature.alarms.AlarmsRoute
import com.dayflow.feature.calendar.CalendarRoute
import com.dayflow.feature.library.LibraryRoute
import com.dayflow.feature.onboarding.OnboardingRoute
import com.dayflow.feature.review.ReviewRoute
import com.dayflow.feature.settings.SettingsRoute
import com.dayflow.feature.today.TodayRoute
import com.dayflow.i18n.DayflowLocale

/** Routes are constants, not strings scattered through the graph. */
public object Routes {
    public const val Onboarding: String = "onboarding"
    public const val Today: String = "today"
    public const val Calendar: String = "calendar"
    public const val Alarms: String = "alarms"
    public const val Library: String = "library"
    public const val Review: String = "review"
    public const val Settings: String = "settings"
}

private data class Destination(val route: String, val icon: ImageVector, val labelEn: String, val labelAr: String)

private val destinations: List<Destination> = listOf(
    Destination(Routes.Today, Icons.Filled.Home, "Today", "اليوم"),
    Destination(Routes.Calendar, Icons.Filled.DateRange, "Planner", "المخطط"),
    Destination(Routes.Alarms, Icons.Filled.Notifications, "Alarms", "المنبهات"),
    Destination(Routes.Library, Icons.Filled.List, "Library", "المكتبة"),
    Destination(Routes.Review, Icons.Filled.List, "Review", "المراجعة"),
    Destination(Routes.Settings, Icons.Filled.Settings, "Settings", "الإعدادات"),
)

@Composable
public fun DayflowApp(
    locale: DayflowLocale,
    themeId: String?,
    startOnboarding: Boolean,
    navController: NavHostController = rememberNavController(),
) {
    DayflowTheme(locale = locale, themeId = themeId) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBar = currentRoute != null && currentRoute != Routes.Onboarding
        Scaffold(
            bottomBar = {
                if (showBar) {
                    NavigationBar {
                        destinations.forEach { destination ->
                            NavigationBarItem(
                                selected = currentRoute == destination.route,
                                onClick = {
                                    if (currentRoute != destination.route) {
                                        navController.navigate(destination.route) {
                                            popUpTo(Routes.Today) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = { Icon(destination.icon, contentDescription = null) },
                                label = { Text(if (locale == DayflowLocale.AR) destination.labelAr else destination.labelEn) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = if (startOnboarding) Routes.Onboarding else Routes.Today,
                modifier = Modifier.padding(padding),
            ) {
                composable(Routes.Onboarding) {
                    OnboardingRoute(onFinished = {
                        navController.navigate(Routes.Today) {
                            popUpTo(Routes.Onboarding) { inclusive = true }
                        }
                    })
                }
                composable(Routes.Today) {
                    TodayRoute(onOpenPlanner = { navController.navigate(Routes.Calendar) })
                }
                composable(Routes.Calendar) {
                    CalendarRoute()
                }
                composable(Routes.Alarms) {
                    AlarmsRoute()
                }
                composable(Routes.Library) {
                    LibraryRoute()
                }
                composable(Routes.Review) {
                    ReviewRoute()
                }
                composable(Routes.Settings) {
                    SettingsRoute()
                }
            }
        }
    }
}
