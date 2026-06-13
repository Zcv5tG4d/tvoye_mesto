package com.example.regina_app.presentation.navigation

import android.os.Build
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.ExperimentalSharedTransitionApi
import com.example.regina_app.presentation.collection.CollectionScreen
import com.example.regina_app.presentation.home.HomeScreen
import com.example.regina_app.presentation.moodchart.MoodChartScreen
import com.example.regina_app.presentation.settings.SettingsScreen
import com.example.regina_app.presentation.thoughts.ThoughtsScreen
import com.example.regina_app.presentation.chat.DainsleifChatScreen

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavGraph(navController: NavHostController) {
    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = "main_tabs",
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            composable(
                route = "main_tabs?editCollectionId={editCollectionId}&tab={tab}",
                arguments = listOf(
                    navArgument("editCollectionId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("tab") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val editCollectionId = backStackEntry.arguments?.getString("editCollectionId")?.toLongOrNull()
                val tab = backStackEntry.arguments?.getString("tab")?.toIntOrNull()
                this@SharedTransitionLayout.MainTabsScreen(
                    navController = navController,
                    editCollectionId = editCollectionId,
                    initialTab = tab,
                    animatedVisibilityScope = this@composable
                )
            }

            // Redirects for legacy individual routes to preserve app navigation compatibility
            composable(Screen.Home.route) {
                LaunchedEffect(Unit) {
                    navController.navigate("main_tabs?tab=0") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            composable(
                route = "collection?editId={editId}",
                arguments = listOf(
                    navArgument("editId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val editId = backStackEntry.arguments?.getString("editId")
                LaunchedEffect(editId) {
                    navController.navigate("main_tabs?editCollectionId=$editId") {
                        popUpTo("main_tabs") { inclusive = true }
                    }
                }
            }
            composable(Screen.Thoughts.route) {
                LaunchedEffect(Unit) {
                    navController.navigate("main_tabs?tab=2") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            composable(Screen.MoodChart.route) {
                LaunchedEffect(Unit) {
                    navController.navigate("main_tabs?tab=3") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            composable(Screen.Settings.route) {
                LaunchedEffect(Unit) {
                    navController.navigate("main_tabs?tab=4") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

            composable(
                route = "dainsleif_chat?context={context}&mood={mood}",
                arguments = listOf(
                    navArgument("context") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("mood") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                ),
                enterTransition = {
                    fadeIn(animationSpec = tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(350, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                }
            ) { backStackEntry ->
                val contextText = backStackEntry.arguments?.getString("context")
                val mood = backStackEntry.arguments?.getString("mood")
                this@SharedTransitionLayout.DainsleifChatScreen(
                    navController = navController,
                    animatedVisibilityScope = this@composable,
                    initialContext = contextText,
                    initialMood = mood
                )
            }
        }
    }
}
