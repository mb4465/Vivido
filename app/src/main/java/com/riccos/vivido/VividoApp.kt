package com.riccos.vivido

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.riccos.vivido.data.repository.AuthRepository
import com.riccos.vivido.ui.auth.LoginScreen
import com.riccos.vivido.ui.auth.SignupScreen
import com.riccos.vivido.ui.canvas.CanvasScreen
import com.riccos.vivido.ui.profile.ProfileScreen
import com.riccos.vivido.ui.rooms.RoomListScreen
import com.riccos.vivido.ui.theme.VividBlue
import com.riccos.vivido.ui.theme.VividOrange

import com.riccos.vivido.ui.splash.SplashScreen

sealed class Screen(val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector? = null, val label: String? = null) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Signup : Screen("signup")
    object Dashboard : Screen("dashboard", Icons.Rounded.Dashboard, "Home")
    object Explore : Screen("explore", Icons.Rounded.Explore, "Explore")
    object Starred : Screen("starred", Icons.Rounded.Star, "Starred")
    object Trash : Screen("trash", Icons.Rounded.Delete, "Trash")
    object Profile : Screen("profile", Icons.Rounded.Person, "Profile")
    object Settings : Screen("settings", Icons.Rounded.Settings, "Settings")
    object Canvas : Screen("canvas/{roomId}") {
        fun createRoute(roomId: String) = "canvas/$roomId"
    }
}

@Composable
fun VividoApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    
    val showBottomBar = currentDestination?.route in listOf(
        Screen.Dashboard.route,
        Screen.Explore.route,
        Screen.Starred.route,
        Screen.Trash.route,
        Screen.Profile.route
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val items = listOf(
                        Screen.Dashboard,
                        Screen.Explore,
                        Screen.Starred,
                        Screen.Profile
                    )
                    items.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon!!, contentDescription = screen.label) },
                            label = { Text(screen.label!!) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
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
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController, 
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToDashboard = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Login.route) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToSignup = {
                        navController.navigate(Screen.Signup.route)
                    }
                )
            }
            composable(Screen.Signup.route) {
                SignupScreen(
                    onSignupSuccess = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Signup.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route)
                    }
                )
            }
            composable(Screen.Dashboard.route) {
                RoomListScreen(
                    onRoomClick = { roomId ->
                        navController.navigate(Screen.Canvas.createRoute(roomId))
                    },
                    onLogout = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Dashboard.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Explore.route) {
                ExplorePlaceholder(onRoomClick = { roomId ->
                    navController.navigate(Screen.Canvas.createRoute(roomId))
                })
            }
            composable(Screen.Starred.route) {
                StarredPlaceholder(onRoomClick = { roomId ->
                    navController.navigate(Screen.Canvas.createRoute(roomId))
                })
            }
            composable(Screen.Trash.route) {
                TrashPlaceholder(onRoomRestore = {
                    navController.navigate(Screen.Dashboard.route)
                })
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onDeleteAccount = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0)
                        }
                    }
                )
            }
            composable(Screen.Settings.route) {
                // TODO: Implement SettingsScreen
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Settings") }
            }
            composable(
                route = Screen.Canvas.route,
                arguments = listOf(navArgument("roomId") { type = NavType.StringType })
            ) { backStackEntry ->
                val roomId = backStackEntry.arguments?.getString("roomId") ?: return@composable
                val authRepository = AuthRepository()
                val user = authRepository.currentUser
                
                CanvasScreen(
                    roomId = roomId,
                    userId = user?.id ?: "unknown",
                    userName = user?.email?.substringBefore("@") ?: "Anonymous"
                )
            }
        }
    }
}

@Composable
fun ExplorePlaceholder(onRoomClick: (String) -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(64.dp), tint = VividBlue)
            Spacer(Modifier.height(16.dp))
            Text("Community Showcase", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Discover what others are creating", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            LinearProgressIndicator(modifier = Modifier.width(200.dp), color = VividBlue)
            Text("Curating fresh boards...", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun StarredPlaceholder(onRoomClick: (String) -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Star, null, modifier = Modifier.size(64.dp), tint = VividOrange)
            Spacer(Modifier.height(16.dp))
            Text("Your Favorites", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Quick access to your most important boards", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            Text("No starred boards yet", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun TrashPlaceholder(onRoomRestore: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(16.dp))
            Text("Trash Folder", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Items here will be permanently deleted after 30 days", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            OutlinedButton(onClick = onRoomRestore, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Text("View Archived Items")
            }
        }
    }
}
