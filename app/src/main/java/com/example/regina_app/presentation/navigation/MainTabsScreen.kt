package com.example.regina_app.presentation.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.example.regina_app.presentation.collection.CollectionScreen
import com.example.regina_app.presentation.home.HomeScreen
import com.example.regina_app.presentation.moodchart.MoodChartScreen
import com.example.regina_app.presentation.settings.SettingsScreen
import com.example.regina_app.presentation.thoughts.ThoughtsScreen
import kotlinx.coroutines.launch

import com.example.regina_app.ui.theme.MainScreenColors

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.MainTabsScreen(
    navController: NavHostController,
    editCollectionId: Long? = null,
    initialTab: Int? = null,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val coroutineScope = rememberCoroutineScope()

    // 5 pages: Home (0), Collection (1), Thoughts (2), MoodChart (3), Settings (4)
    val pagerState = rememberPagerState(pageCount = { 5 })

    // Internal mutable state for editCollectionId so it can be changed at runtime
    var activeEditCollectionId by remember { mutableStateOf(editCollectionId) }

    // Auto-scroll to tab if editCollectionId or initialTab is provided
    LaunchedEffect(editCollectionId, initialTab) {
        if (editCollectionId != null) {
            activeEditCollectionId = editCollectionId
            pagerState.scrollToPage(1)
        } else if (initialTab != null) {
            pagerState.scrollToPage(initialTab)
        }
    }

    // Helper to navigate to collection and optionally open an item for editing
    val navigateToCollection: (Long?) -> Unit = { id ->
        activeEditCollectionId = id
        coroutineScope.launch { pagerState.animateScrollToPage(1) }
    }

    // Helper to navigate to any page by index
    val navigateToPage: (Int) -> Unit = { index ->
        coroutineScope.launch {
            val distance = kotlin.math.abs(pagerState.currentPage - index)
            if (distance > 1) {
                // Если прыжок через несколько страниц — мгновенно, без анимации-пролистывания
                pagerState.scrollToPage(index)
            } else {
                pagerState.animateScrollToPage(index)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MainScreenColors.BackgroundDark,
        bottomBar = {
            BottomNavBar(
                selectedIndex = pagerState.currentPage,
                onTabSelected = { index -> navigateToPage(index) }
            )
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            userScrollEnabled = true,
            // beyondViewportPageCount = 1: предкомпонуем соседние страницы (на 1 влево/вправо).
            // Это гарантирует, что соседний экран уже измерен и скомпонован, что убирает лаги при свайпе.
            beyondViewportPageCount = 1,
            key = { page -> page }
        ) { page ->
            when (page) {
                0 -> {
                    HomeScreen(
                        navController = navController,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onNavigateToCollection = navigateToCollection,
                        onNavigateToPage = navigateToPage
                    )
                }
                1 -> {
                    CollectionScreen(
                        editItemId = activeEditCollectionId,
                        onClearEditId = { activeEditCollectionId = null },
                        onBackClick = { navigateToPage(0) }
                    )
                }
                2 -> {
                    ThoughtsScreen(navController = navController)
                }
                3 -> {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        MoodChartScreen()
                    } else {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            androidx.compose.material3.Text("Required Android 8.0+")
                        }
                    }
                }
                4 -> {
                    SettingsScreen()
                }
            }
        }
    }
}
