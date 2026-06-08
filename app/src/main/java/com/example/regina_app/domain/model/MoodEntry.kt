package com.example.regina_app.domain.model

import java.time.LocalDate

data class MoodEntry(
    val id: Long,
    val emojiIndex: Int,
    val emoji: String,        // берётся из EmojiScale.entries[emojiIndex-1].emoji
    val label: String,        // 'радость', 'грусть' и т.д.
    val timestamp: Long,
    val date: LocalDate
)

data class DayMoodSummary(
    val date: LocalDate,
    val average: Float,       // среднее арифметическое emojiIndex за день
    val entries: List<MoodEntry>  // все отметки за день (для кривой внутри дня)
)
