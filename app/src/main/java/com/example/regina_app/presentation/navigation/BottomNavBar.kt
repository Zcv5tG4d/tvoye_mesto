package com.example.regina_app.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.regina_app.util.scaleOnPress

private val navScreens = listOf(
    Screen.Home,
    Screen.Collection,
    Screen.Thoughts,
    Screen.MoodChart,
    Screen.Settings
)

private val NavBg        = Color(0x70241E50)   // фон нижней навбары
private val CardBorder   = Color(0x40FFFFFF)   // белая рамка с прозрачностью
private val TextPurple   = Color(0xFFBBAEEE)   // светло-лиловый текст
private val ActiveCircle = Color(0x90504090)   // кружок активной иконки

@Composable
fun BottomNavBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
            .navigationBarsPadding()
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(33.dp))
            .background(NavBg)
            .border(1.dp, CardBorder, RoundedCornerShape(33.dp))
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        navScreens.forEachIndexed { index, screen ->
            val selected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }

            if (selected) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(ActiveCircle)
                        .scaleOnPress(interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .scaleOnPress(interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = TextPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
