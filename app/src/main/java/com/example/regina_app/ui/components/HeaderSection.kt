package com.example.regina_app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.regina_app.R

@Composable
fun HeaderSection(modifier: Modifier = Modifier) {
    // ColorMatrix: maps pixel luminosity → alpha channel.
    // Dark background pixels become transparent, light text stays opaque.
    // A' = 1.5*R + 1.5*G + 1.5*B - 180
    //   dark  (25,20,38)   → A' ≈ -55  → clamped 0   (transparent)
    //   light (179,153,204)→ A' ≈ 624  → clamped 255 (opaque)
    val luminosityToAlpha = ColorMatrix(
        floatArrayOf(
            1f,   0f,   0f,   0f,   0f,   // R' = R  (keep color)
            0f,   1f,   0f,   0f,   0f,   // G' = G
            0f,   0f,   1f,   0f,   0f,   // B' = B
            1.5f, 1.5f, 1.5f, 0f, -180f   // A' = brightness → alpha
        )
    )

    Image(
        painter = painterResource(R.drawable.figma_header_title),
        contentDescription = "добро пожаловать в твоё место",
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        contentScale = ContentScale.FillWidth,
        colorFilter = ColorFilter.colorMatrix(luminosityToAlpha)
    )
}
