package com.example.regina_app.domain.model

import java.time.LocalDate

data class MoodPoint(
    val date: LocalDate,
    val mood: String, // 'тихо' | 'темно' | 'остро' | 'тепло'
    val value: Float // числовое значение для оси Y
)
