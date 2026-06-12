package com.example.regina_app.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.regina_app.ui.theme.MainScreenColors

fun Modifier.glassSurface(
    cornerRadius: Dp = 28.dp,
    fillColor: Color = Color(0xFFD0CCEE).copy(alpha = 0.10f),
    borderAlpha: Float = 0.50f,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(fillColor)
        .border(
            width = 1.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = borderAlpha),
                    Color.White.copy(alpha = 0.15f),
                    Color.White.copy(alpha = 0.05f)
                )
            ),
            shape = shape
        )
}

/** Карточка главного экрана — glassmorphism по Figma Frame 1. */
fun Modifier.homeGlassCard(
    cornerRadius: Dp = 49.dp,
    fillColor: Color = MainScreenColors.GlassFill,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(fillColor)
        .border(0.5.dp, MainScreenColors.GlassBorder.copy(alpha = 0.35f), shape)
}

// Для blur-эффекта за стеклом (API 31+)
@Composable
fun Modifier.glassBlur(radius: Dp = 15.dp): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius)
    } else {
        this // на старых API — только полупрозрачность без blur
    }
}
