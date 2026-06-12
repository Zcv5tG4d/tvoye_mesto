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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.regina_app.ui.components.glassSurface
import com.example.regina_app.ui.components.LocalHazeState
import com.example.regina_app.ui.theme.MainScreenColors
import com.example.regina_app.util.scaleOnPress
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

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
    val hazeState = LocalHazeState.current
    Row(
        modifier = Modifier
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
            .navigationBarsPadding()
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color.Transparent,
                    tints = listOf(
                        HazeTint(Color(0xFFD5CAFF).copy(alpha = 0.05f)),
                        HazeTint(Color.White.copy(alpha = 0.02f))
                    ),
                    blurRadius = 120.dp,
                    noiseFactor = 0f
                )
            )
            .glassSurface(cornerRadius = 32.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        navScreens.forEachIndexed { index, screen ->
            val isSelected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(
                        if (isSelected) {
                            Modifier.background(
                                color = MainScreenColors.GlassFill,
                                shape = RoundedCornerShape(16.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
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
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
