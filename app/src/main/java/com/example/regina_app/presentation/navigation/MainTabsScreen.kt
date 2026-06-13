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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.example.regina_app.presentation.collection.CollectionScreen
import com.example.regina_app.presentation.home.HomeScreen
import com.example.regina_app.presentation.moodchart.MoodChartScreen
import com.example.regina_app.presentation.settings.SettingsScreen
import com.example.regina_app.presentation.thoughts.ThoughtsScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import androidx.compose.runtime.CompositionLocalProvider
import com.example.regina_app.ui.components.LocalHazeState
import dev.chrisbanes.haze.HazeState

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

    var activeEditCollectionId by remember { mutableStateOf(editCollectionId) }
    var tabsWarmedUp by rememberSaveable { mutableStateOf(false) }
    val hazeState = remember { HazeState() }

    // Прогрев всех вкладок под сплэшем — первое переключение без фриза.
    LaunchedEffect(Unit) {
        if (!tabsWarmedUp) {
            delay(350)
            val homePage = pagerState.currentPage
            for (page in 0 until 5) {
                if (page != homePage) {
                    pagerState.scrollToPage(page)
                    yield()
                    delay(32)
                }
            }
            pagerState.scrollToPage(homePage)
            tabsWarmedUp = true
        }
    }

    LaunchedEffect(editCollectionId, initialTab) {
        if (editCollectionId != null) {
            activeEditCollectionId = editCollectionId
            pagerState.scrollToPage(1)
        } else if (initialTab != null) {
            pagerState.scrollToPage(initialTab)
        }
    }

    val navigateToCollection: (Long?) -> Unit = { id ->
        activeEditCollectionId = id
        coroutineScope.launch { pagerState.animateScrollToPage(1) }
    }

    val navigateToPage: (Int) -> Unit = { index ->
        coroutineScope.launch {
            val distance = kotlin.math.abs(pagerState.currentPage - index)
            if (distance > 1) {
                pagerState.scrollToPage(index)
            } else {
                pagerState.animateScrollToPage(index)
            }
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
            com.example.regina_app.ui.components.CelestialBackground(
                modifier = Modifier.fillMaxSize(),
                hazeState = hazeState
            )
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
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
            beyondViewportPageCount = if (tabsWarmedUp) 1 else 0,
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
    }
}
