package com.example.regina_app.domain.repository

import com.example.regina_app.data.local.dao.DailyAvgResult
import com.example.regina_app.domain.model.Mood
import kotlinx.coroutines.flow.Flow

interface MoodRepository {
    fun getAllMoods(): Flow<List<Mood>>
    fun getMoodsInRange(from: Long, to: Long): Flow<List<Mood>>
    fun getEntriesForDay(dayStart: Long): Flow<List<Mood>>
    fun getDailyAverages(from: Long, to: Long): Flow<List<DailyAvgResult>>
    suspend fun insertMood(mood: Mood)
    suspend fun deleteMood(id: Long)
    suspend fun deleteAllMoods()
}
