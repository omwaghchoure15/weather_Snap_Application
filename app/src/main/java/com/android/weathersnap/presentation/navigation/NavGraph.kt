package com.android.weathersnap.presentation.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.android.weathersnap.presentation.screen.camera.CameraScreen
import com.android.weathersnap.presentation.screen.report.CreateReportScreen
import com.android.weathersnap.presentation.screen.saved.SavedReportsScreen
import com.android.weathersnap.presentation.screen.weather.WeatherScreen

sealed class Screen(val route: String) {
    object Weather: Screen("weather")
    object CreateReport: Screen("create_report/{weatherJson}") {
        fun createRoute(weatherJson: String) = "create_report/$weatherJson"
    }
    object Camera: Screen("camera")
    object SavedReports: Screen("saved_reports")
}

@Composable
fun WeatherSnapNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Weather.route,
        enterTransition = { slideInHorizontally(tween(300)) { it } + fadeIn(tween(300)) },
        exitTransition = { slideOutHorizontally(tween(300)) { -it } + fadeOut(tween(300)) },
        popEnterTransition = { slideInHorizontally(tween(300)) { -it } + fadeIn(tween(300)) },
        popExitTransition = { slideOutHorizontally(tween(300)) { it } + fadeOut(tween(300)) },
    ) {
        composable(Screen.Weather.route) {
            WeatherScreen(
                onNavigateToReports = { navController.navigate(Screen.SavedReports.route) },
                onCreateReport = { weatherJson ->
                    navController.navigate(Screen.CreateReport.createRoute(weatherJson))
                },
            )
        }

        composable(
            route = Screen.CreateReport.route,
            arguments = listOf(navArgument("weatherJson") { type = NavType.StringType }),
        ) {
            CreateReportScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCamera = { navController.navigate(Screen.Camera.route) },
                onReportSaved = {
                    navController.navigate(Screen.SavedReports.route) {
                        popUpTo(Screen.Weather.route)
                    }
                },
                navController = navController,
            )
        }

        composable(Screen.Camera.route) {
            CameraScreen(
                onImageCaptured = { imagePath ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("captured_image_path", imagePath)
                    navController.popBackStack()
                },
                onClose = { navController.popBackStack() },
            )
        }

        composable(Screen.SavedReports.route) {
            SavedReportsScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
