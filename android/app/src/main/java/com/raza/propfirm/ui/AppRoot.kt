package com.raza.propfirm.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.raza.propfirm.ui.components.Atmosphere
import com.raza.propfirm.ui.components.motionAllowed
import com.raza.propfirm.ui.screens.AccountsScreen
import com.raza.propfirm.ui.screens.AlertsScreen
import com.raza.propfirm.ui.screens.FirmScreen
import com.raza.propfirm.ui.screens.HomeScreen
import com.raza.propfirm.ui.screens.IntelligenceScreen
import com.raza.propfirm.ui.screens.SettingsScreen
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.vm.MainViewModel

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "HOME", Icons.Outlined.Home),
    Tab("accounts", "ACCOUNTS", Icons.Outlined.AccountBalanceWallet),
    Tab("intelligence", "INTEL", Icons.Outlined.QueryStats),
    Tab("alerts", "ALERTS", Icons.Outlined.Notifications),
    Tab("settings", "SETTINGS", Icons.Outlined.Settings),
)

@Composable
fun AppRoot(vm: MainViewModel, startTab: String? = null) {
    val state by vm.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val motion = motionAllowed(vm.prefs.reduceMotion)
    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route ?: "home"

    LaunchedEffect(state.toast) {
        state.toast?.let {
            snackbar.showSnackbar(it)
            vm.clearToast()
        }
    }
    LaunchedEffect(startTab) {
        if (startTab != null && tabs.any { it.route == startTab }) {
            nav.navigate(startTab) { launchSingleTop = true }
        }
    }

    Atmosphere {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .padding(bottom = bottomInset)
                ) {
                    NavigationBar(
                        containerColor = RazaColors.Graphite.copy(alpha = 0.92f),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp)),
                    ) {
                        tabs.forEach { tab ->
                            val selected = route == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        nav.navigate(tab.route) {
                                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        tab.icon, contentDescription = tab.label,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                label = {
                                    Text(tab.label, fontSize = 8.sp, letterSpacing = 0.8.sp)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RazaColors.Cyan,
                                    selectedTextColor = RazaColors.Cyan,
                                    unselectedIconColor = RazaColors.TextDim,
                                    unselectedTextColor = RazaColors.TextDim,
                                    indicatorColor = RazaColors.Electric.copy(alpha = 0.22f),
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding()),
                enterTransition = { fadeIn(tween(280)) + slideInHorizontally(tween(280)) { it / 12 } },
                exitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 16 } },
            ) {
                composable("home") {
                    HomeScreen(
                        state = state, motion = motion,
                        onOpenFirm = { nav.navigate("firm/$it") },
                        onRefresh = vm::refresh,
                        onAlerts = { nav.navigate("alerts") },
                        onMonitor = vm::runMonitor,
                    )
                }
                composable("accounts") {
                    AccountsScreen(
                        state = state, motion = motion,
                        onOpenFirm = { nav.navigate("firm/$it") },
                        onRefresh = vm::refresh,
                    )
                }
                composable("intelligence") {
                    IntelligenceScreen(
                        state = state,
                        onOpenFirm = { nav.navigate("firm/$it") },
                        onMarkAllRead = vm::markAllRead,
                    )
                }
                composable("alerts") {
                    AlertsScreen(
                        state = state,
                        onMarkRead = vm::markRead,
                        onMarkAll = vm::markAllRead,
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        state = state, vm = vm, motion = motion,
                    )
                }
                composable("firm/{slug}") { entry ->
                    val slug = entry.arguments?.getString("slug").orEmpty()
                    LaunchedEffect(slug) { vm.loadFirm(slug) }
                    FirmScreen(
                        state = state, slug = slug, motion = motion,
                        onBack = { nav.popBackStack() },
                        onRefresh = { vm.loadFirm(slug, force = true) },
                    )
                }
            }
        }
    }
}
