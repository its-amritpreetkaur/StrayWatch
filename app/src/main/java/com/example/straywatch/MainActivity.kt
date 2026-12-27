package com.example.straywatch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.straywatch.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

data class BottomNavItem(val title: String, val route: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load saved settings (dark/light mode) before the first screen is drawn
        Prefs.init(applicationContext)
        Notifier.createChannel(applicationContext)
        seedSampleReportsIfNeeded()

        setContent {
            StrayWatchTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                // Bottom bar on main tabs
                val showBottomBar = currentRoute == "home" || currentRoute == "my_reports" || currentRoute == "vets_ngos" || currentRoute == "profile"

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Background,
                    bottomBar = {
                        if (showBottomBar) {
                            val items = listOf(
                                BottomNavItem("Home", "home", Icons.Default.Home),
                                BottomNavItem("Reports", "my_reports", Icons.Default.List),
                                BottomNavItem("Vets", "vets_ngos", Icons.Default.LocalHospital),
                                BottomNavItem("Profile", "profile", Icons.Default.Person)
                            )
                            NavigationBar(containerColor = SurfaceDark) {
                                items.forEach { item ->
                                    NavigationBarItem(
                                        icon = { Icon(item.icon, contentDescription = item.title) },
                                        label = { Text(item.title) },
                                        selected = currentRoute == item.route,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Primary,
                                            unselectedIconColor = TextSecondary,
                                            selectedTextColor = Primary,
                                            unselectedTextColor = TextSecondary,
                                            indicatorColor = SurfaceElevated
                                        ),
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "splash",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("splash") {
                            SplashScreen()
                            LaunchedEffect(Unit) {
                                delay(1500)
                                // Already signed in? Skip the login screen (session is remembered)
                                val next = if (FirebaseAuth.getInstance().currentUser != null) "home" else "login"
                                navController.navigate(next) { popUpTo("splash") { inclusive = true } }
                            }
                        }
                        composable("login") {
                            LoginScreen(
                                onLoginClick = { email ->
                                    val next = if (email.contains("admin", ignoreCase = true) || email.endsWith("@muncorp.gov")) "admin_dashboard" else "home"
                                    navController.navigate(next) { popUpTo("login") { inclusive = true } }
                                },
                                onSignupClick = { navController.navigate("signup") },
                                onAdminLoginClick = { navController.navigate("admin_dashboard") }
                            )
                        }
                        composable("signup") {
                            SignupScreen(
                                onSignupClick = { navController.navigate("home") { popUpTo("login") { inclusive = true } } },
                                onLoginClick = { navController.navigate("login") { popUpTo("login") { inclusive = true } } }
                            )
                        }
                        composable("admin_dashboard") {
                            AdminDashboardScreen(onLogoutClick = { navController.navigate("login") { popUpTo(0) } })
                        }
                        composable("emergency_dispatch") {
                            EmergencyDispatchScreen(
                                onBackClick = { navController.popBackStack() },
                                onSubmitSuccess = { navController.popBackStack() }
                            )
                        }
                        composable("home") {
                            HomeMapScreen(
                                onMapClick = { navController.navigate("full_map") },
                                onReportClick = { navController.navigate("add_report") },
                                onProfileClick = { navController.navigate("profile") },
                                onEmergencyClick = { navController.navigate("emergency_dispatch") }
                            )
                        }
                        composable("full_map") {
                            // Real Google map + heatmap. To fall back to the stylized globe instead,
                            // replace this call with FullHeatmapScreen(...) using the same three arguments.
                            RealMapScreen(
                                onBackClick = { navController.popBackStack() },
                                onHotspotClick = { reportId -> navController.navigate("report_detail/$reportId") },
                                onAddReportClick = { navController.navigate("add_report") }
                            )
                        }
                        composable("add_report") {
                            AddReportScreen(
                                onSubmitClick = { navController.popBackStack() },
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = "report_detail/{reportId}",
                            arguments = listOf(navArgument("reportId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            ReportDetailScreen(
                                reportId = backStackEntry.arguments?.getString("reportId"),
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("edit_report") {
                            EditReportScreen(
                                onSaveClick = { navController.popBackStack() },
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable("my_reports") {
                            MyReportsScreen(
                                onItemClick = { reportId -> navController.navigate("report_detail/$reportId") },
                                onEditClick = { navController.navigate("edit_report") }
                            )
                        }
                        composable("vets_ngos") {
                            VetNgoScreen(onEmergencyClick = { navController.navigate("emergency_dispatch") })
                        }
                        composable("profile") {
                            ProfileScreen(
                                onSettingsClick = { navController.navigate("settings") },
                                onMyReportsClick = { navController.navigate("my_reports") },
                                onEditProfileClick = { navController.navigate("edit_profile") },
                                onHelpClick = { navController.navigate("help") }
                            )
                        }
                        composable("edit_profile") {
                            EditProfileScreen(onBackClick = { navController.popBackStack() })
                        }
                        composable("settings") {
                            SettingsScreen(
                                onLogoutClick = { navController.navigate("login") { popUpTo(0) } },
                                onBackClick = { navController.popBackStack() },
                                onEditProfileClick = { navController.navigate("edit_profile") },
                                onHelpClick = { navController.navigate("help") }
                            )
                        }
                        composable("help") {
                            HelpScreen(onBackClick = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }

    private fun seedSampleReportsIfNeeded() {
        val db = FirebaseFirestore.getInstance()
        db.collection("reports").limit(1).get().addOnSuccessListener { snapshot ->
            if (snapshot.isEmpty) {
                val sampleReports = listOf(
                    hashMapOf(
                        "userId" to "sample_user_1",
                        "authorName" to "Aarav Sharma",
                        "hazardType" to "Stray Dogs",
                        "locationDetail" to "Civil Lines near Central Park",
                        "imageUrl" to "",
                        "status" to "Reported",
                        "latitude" to 30.9010,
                        "longitude" to 75.8573,
                        "confirmCount" to 4L,
                        "resolveWeight" to 2L,
                        "fakeFlagCount" to 0L,
                        "timestamp" to System.currentTimeMillis() - 1800000L
                    ),
                    hashMapOf(
                        "userId" to "sample_user_2",
                        "authorName" to "Priya Singh",
                        "hazardType" to "Cattle Herd",
                        "locationDetail" to "GT Road Bypass Junction",
                        "imageUrl" to "",
                        "status" to "Reported",
                        "latitude" to 30.9120,
                        "longitude" to 75.8680,
                        "confirmCount" to 6L,
                        "resolveWeight" to 4L,
                        "fakeFlagCount" to 0L,
                        "timestamp" to System.currentTimeMillis() - 3600000L
                    ),
                    hashMapOf(
                        "userId" to "sample_user_3",
                        "authorName" to "Rahul Verma",
                        "hazardType" to "Injured Dog",
                        "locationDetail" to "Model Town Market Lane 4",
                        "imageUrl" to "",
                        "status" to "Reported",
                        "latitude" to 30.8950,
                        "longitude" to 75.8450,
                        "confirmCount" to 2L,
                        "resolveWeight" to 1L,
                        "fakeFlagCount" to 0L,
                        "timestamp" to System.currentTimeMillis() - 7200000L
                    )
                )
                sampleReports.forEach { report ->
                    db.collection("reports").add(report)
                }
            }
        }
    }
}
