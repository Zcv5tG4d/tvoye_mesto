package com.example.regina_app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    cornerRadius: Dp = 16.dp,
    tintColor: Color = Color(0xFFD5CAFF),
    tintAlpha: Float = 0.05f,
    whiteAlpha: Float = 0.02f,
    blurRadius: Dp = 120.dp,
    noiseFactor: Float = 0f,
    borderAlpha: Float = 0.55f,
    borderBrush: Brush? = null,
    borderWidth: Dp = 2.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val finalBorderBrush = borderBrush ?: Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = borderAlpha),
            Color.White.copy(alpha = borderAlpha / 2.5f),
            Color.Transparent
        )
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color.Transparent,
                    tints = listOf(
                        HazeTint(tintColor.copy(alpha = tintAlpha)),
                        HazeTint(Color.White.copy(alpha = whiteAlpha))
                    ),
                    blurRadius = blurRadius,
                    noiseFactor = noiseFactor
                )
            )
            .border(
                width = borderWidth,
                brush = finalBorderBrush,
                shape = RoundedCornerShape(cornerRadius)
            ),
        content = content
    )
}
