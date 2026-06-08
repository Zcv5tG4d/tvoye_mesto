package com.example.regina_app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mood_table",
    indices = [
        Index(value = ["date"]),
        Index(value = ["timestamp"])
    ]
)
data class MoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emojiIndex: Int,
    val timestamp: Long,
    val date: Long
)
