package com.example.regina_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.regina_app.ui.theme.MainScreenColors

@Composable
fun HeaderSection(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "добро пожаловать в",
            color = MainScreenColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            GlowingStar(size = 20.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "ТВОЁ МЕСТО",
                style = TextStyle(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MainScreenColors.TitlePurple,
                    shadow = Shadow(
                        color = MainScreenColors.TitleGlow,
                        blurRadius = 24f,
                    ),
                    letterSpacing = 2.sp,
                ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            GlowingStar(size = 20.dp)
        }
    }
}

@Composable
private fun GlowingStar(size: androidx.compose.ui.unit.Dp) {
    Text(
        text = "✦",
        fontSize = (size.value).sp,
        color = MainScreenColors.TitleGlow,
        style = TextStyle(
            shadow = Shadow(
                color = MainScreenColors.TitleGlow,
                blurRadius = 12f,
            )
        ),
    )
}
