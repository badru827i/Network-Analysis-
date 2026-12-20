package com.badru827i.networkanalysis.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.badru827i.networkanalysis.ui.components.FuturisticBackdrop
import com.badru827i.networkanalysis.ui.screens.DashboardScreen
import com.badru827i.networkanalysis.ui.screens.DiagnosticsScreen
import com.badru827i.networkanalysis.ui.screens.LoginScreen
import com.badru827i.networkanalysis.ui.screens.SecurityScreen
import com.badru827i.networkanalysis.ui.screens.SettingsScreen
import com.badru827i.networkanalysis.ui.screens.SplashScreen
import com.badru827i.networkanalysis.ui.state.NetworkViewModel
import com.badru827i.networkanalysis.ui.theme.ElectricBlue
import com.badru827i.networkanalysis.ui.theme.Indigo500
import com.badru827i.networkanalysis.ui.theme.LocalGlassPalette
import com.badru827i.networkanalysis.ui.theme.PurpleNeon

sealed class AppRoute(val route: String) {
    data object Splash : AppRoute("splash")
    data object Login : AppRoute("login")
    data object Dashboard : AppRoute("dashboard")
    data object Diagnostics : AppRoute("diagnostics")
    data object Security : AppRoute("security")
    data object Settings : AppRoute("settings")
}

private data class NavTab(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector
)

private val BottomTabs = listOf(
    NavTab(AppRoute.Dashboard, "Overview", Icons.Rounded.Dashboard),
    NavTab(AppRoute.Diagnostics, "Tools", Icons.Rounded.NetworkCheck),
    NavTab(AppRoute.Security, "Security", Icons.Rounded.Security),
    NavTab(AppRoute.Settings, "Settings", Icons.Rounded.Settings)
)

@Composable
fun NetworkAnalysisRoot(viewModel: NetworkViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()

    val showBottomBar = currentRoute in BottomTabs.map { it.route.route }

    FuturisticBackdrop {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    GlassBottomBar(
                        currentRoute = currentRoute,
                        onSelect = { tab ->
                            navController.navigate(tab.route.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppRoute.Splash.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(AppRoute.Splash.route) {
                    SplashScreen(
                        onFinished = {
                            val next = if (onboardingCompleted) AppRoute.Dashboard.route else AppRoute.Login.route
                            navController.navigate(next) {
                                popUpTo(AppRoute.Splash.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(AppRoute.Login.route) {
                    LoginScreen(
                        viewModel = viewModel,
                        onEnterDashboard = {
                            navController.navigate(AppRoute.Dashboard.route) {
                                popUpTo(AppRoute.Login.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(AppRoute.Dashboard.route) {
                    DashboardScreen(
                        viewModel = viewModel,
                        onOpenDiagnostics = {
                            navController.navigate(AppRoute.Diagnostics.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(AppRoute.Diagnostics.route) {
                    DiagnosticsScreen(viewModel = viewModel)
                }

                composable(AppRoute.Security.route) {
                    SecurityScreen(viewModel = viewModel)
                }

                composable(AppRoute.Settings.route) {
                    SettingsScreen(
                        viewModel = viewModel,
                        onSignedOut = {
                            navController.navigate(AppRoute.Login.route) {
                                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassBottomBar(
    currentRoute: String?,
    onSelect: (NavTab) -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(shape)
                .background(glass.navBarFill)
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(listOf(glass.glassBorderStart, glass.glassBorderEnd)),
                    shape = shape
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabs.forEach { tab ->
                val selected = currentRoute == tab.route.route
                val itemShape = RoundedCornerShape(16.dp)
                val activeBrush = if (selected) {
                    Brush.horizontalGradient(
                        listOf(Indigo500.copy(alpha = 0.28f), PurpleNeon.copy(alpha = 0.28f))
                    )
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(itemShape)
                        .background(activeBrush)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) ElectricBlue else glass.textSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) glass.textPrimary else glass.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
