package com.example.regina_app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.regina_app.data.local.dao.CollectionItemDao
import com.example.regina_app.data.local.dao.MoodDao
import com.example.regina_app.data.local.dao.ThoughtDao
import com.example.regina_app.data.local.entity.CollectionItemEntity
import com.example.regina_app.data.local.entity.MoodEntity
import com.example.regina_app.data.local.entity.ThoughtEntity

import com.example.regina_app.data.local.dao.ChatMessageDao
import com.example.regina_app.data.local.entity.ChatMessageEntity

@Database(
    entities = [
        ThoughtEntity::class,
        CollectionItemEntity::class,
        MoodEntity::class,
        ChatMessageEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun thoughtDao(): ThoughtDao
    abstract fun collectionItemDao(): CollectionItemDao
    abstract fun moodDao(): MoodDao
    abstract fun chatMessageDao(): ChatMessageDao
}
