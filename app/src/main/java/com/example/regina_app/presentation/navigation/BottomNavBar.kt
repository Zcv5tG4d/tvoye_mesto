package com.example.regina_app.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.regina_app.ui.components.glassSurface
import com.example.regina_app.ui.theme.MainScreenColors
import com.example.regina_app.util.scaleOnPress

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
    Row(
        modifier = Modifier
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
            .navigationBarsPadding()
            .fillMaxWidth()
            .height(64.dp)
            .glassSurface(cornerRadius = 32.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        navScreens.forEachIndexed { index, screen ->
            val isSelected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }

            if (index == 2) { // Central button - Edit/Thoughts (Pencil)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MainScreenColors.GlassFill, CircleShape)
                        .scaleOnPress(interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(index) }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = if (isSelected) MainScreenColors.NavActive else MainScreenColors.NavInactive,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = screen.icon,
                    contentDescription = screen.title,
                    tint = if (isSelected) MainScreenColors.NavActive else MainScreenColors.NavInactive,
                    modifier = Modifier
                        .size(28.dp)
                        .scaleOnPress(interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(index) }
                        ),
                )
            }
        }
    }
}
