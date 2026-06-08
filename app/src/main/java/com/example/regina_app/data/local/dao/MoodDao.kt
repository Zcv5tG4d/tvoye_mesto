package com.example.regina_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.regina_app.data.local.entity.MoodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mood: MoodEntity): Long

    @Query("SELECT * FROM mood_table WHERE date = :dayStart ORDER BY timestamp ASC")
    fun getEntriesForDay(dayStart: Long): Flow<List<MoodEntity>>

    @Query("SELECT date, AVG(emojiIndex) as avg FROM mood_table WHERE date >= :from AND date <= :to GROUP BY date ORDER BY date ASC")
    fun getDailyAverages(from: Long, to: Long): Flow<List<DailyAvgResult>>

    @Query("DELETE FROM mood_table WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM mood_table")
    suspend fun deleteAll()
}

data class DailyAvgResult(val date: Long, val avg: Float)
