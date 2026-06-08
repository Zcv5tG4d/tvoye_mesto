package com.example.regina_app.domain.model

data class Mood(
    val id: Long = 0,
    val emojiIndex: Int,
    val timestamp: Long,
    val date: Long
)
