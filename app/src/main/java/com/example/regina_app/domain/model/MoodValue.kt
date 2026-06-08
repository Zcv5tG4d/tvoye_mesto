package com.example.regina_app.domain.model

object MoodValue {
    fun toFloat(mood: String): Float = when (mood) {
        "тихо" -> 1f   // спокойное
        "темно" -> 2f  // меланхолия
        "остро" -> 3f  // напряжение
        "тепло" -> 4f  // тепло/радость
        else -> 0f
    }

    fun toColor(mood: String): Int = when (mood) {
        "тихо" -> 0xFF6b4a7a.toInt()
        "темно" -> 0xFF3B1A4B.toInt()
        "остро" -> 0xFFd4b8e8.toInt()
        "тепло" -> 0xFFa080b8.toInt()
        else -> 0xFF4E2464.toInt()
    }
}
