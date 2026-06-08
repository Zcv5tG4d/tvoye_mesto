package com.example.regina_app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Главная", Icons.Outlined.Home)
    object Collection : Screen("collection", "Галерея", Icons.Outlined.Photo)
    object Thoughts : Screen("thoughts", "Мысли", Icons.Outlined.Create)
    object Settings : Screen("settings", "Настройки", Icons.Outlined.Settings)
    object MoodChart : Screen("mood_chart", "График", Icons.Outlined.BarChart)
    object DainsleifChat : Screen("dainsleif_chat", "Дайнслейф", Icons.Outlined.AutoAwesome)
}
