package com.example.regina_app.presentation.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.sp
import com.example.regina_app.util.scaleOnPress

import androidx.compose.ui.Modifier
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val navScreens = listOf(
    Screen.Home,
    Screen.Collection,
    Screen.Thoughts,
    Screen.MoodChart,
    Screen.Settings
)

@Composable
fun BottomNavBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        color = Color(0xFF1E1B2E),
        shape = RoundedCornerShape(36.dp),
        shadowElevation = 8.dp,
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
            .navigationBarsPadding()
            .fillMaxWidth()
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            modifier = Modifier.height(64.dp),
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            navScreens.forEachIndexed { index, screen ->
                val selected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }

                NavigationBarItem(
                    selected = selected,
                    onClick = { onTabSelected(index) },
                    icon = {
                        Icon(
                            imageVector = screen.icon,
                            contentDescription = screen.title,
                            modifier = Modifier.scaleOnPress(interactionSource)
                        )
                    },
                    alwaysShowLabel = false,
                    interactionSource = interactionSource,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = Color(0xFF8C76EC).copy(alpha = 0.25f),
                        unselectedIconColor = Color(0xFF9E8FFF).copy(alpha = 0.6f)
                    )
                )
            }
        }
    }
}
