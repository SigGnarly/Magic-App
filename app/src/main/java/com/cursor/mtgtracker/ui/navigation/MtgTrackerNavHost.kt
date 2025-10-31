package com.cursor.mtgtracker.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cursor.mtgtracker.MtgTrackerNavIntent
import com.cursor.mtgtracker.ui.setup.SetupScreen
import com.cursor.mtgtracker.ui.state.GameUiState
import com.cursor.mtgtracker.ui.tracker.TrackerScreen

private enum class Destinations(val route: String) {
    Setup("setup"),
    Tracker("tracker")
}

@Composable
fun MtgTrackerNavHost(
    uiState: GameUiState,
    onIntent: (MtgTrackerNavIntent) -> Unit
) {
    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = if (uiState.isInTracker) Destinations.Tracker.route else Destinations.Setup.route

    LaunchedEffect(uiState.isInTracker) {
        val target = if (uiState.isInTracker) Destinations.Tracker.route else Destinations.Setup.route
        if (navController.currentDestination?.route != target) {
            navController.navigate(target) {
                popUpTo(navController.graph.startDestinationId) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Destinations.Setup.route) {
            SetupScreen(state = uiState.setupState) { intent ->
                onIntent(intent)
            }
        }
        composable(Destinations.Tracker.route) {
            val trackerState = uiState.trackerState
            if (trackerState != null) {
                TrackerScreen(state = trackerState) { intent ->
                    onIntent(intent)
                }
            } else {
                // No tracker state loaded; fallback to setup
                SetupScreen(state = uiState.setupState) { intent ->
                    onIntent(intent)
                }
            }
        }
    }
}
