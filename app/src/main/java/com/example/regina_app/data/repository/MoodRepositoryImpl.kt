package com.example.regina_app.data.repository

import com.example.regina_app.data.local.dao.DailyAvgResult
import com.example.regina_app.data.local.dao.MoodDao
import com.example.regina_app.data.mapper.toDomain
import com.example.regina_app.data.mapper.toEntity
import com.example.regina_app.domain.model.Mood
import com.example.regina_app.domain.repository.MoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class MoodRepositoryImpl @Inject constructor(
    private val dao: MoodDao
) : MoodRepository {
    override fun getAllMoods(): Flow<List<Mood>> {
        // Fallback for old codebase compatibility
        return dao.getEntriesForDay(0).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getMoodsInRange(from: Long, to: Long): Flow<List<Mood>> {
        // Fallback for old codebase compatibility
        return dao.getEntriesForDay(from).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getEntriesForDay(dayStart: Long): Flow<List<Mood>> {
        return dao.getEntriesForDay(dayStart).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getDailyAverages(from: Long, to: Long): Flow<List<DailyAvgResult>> {
        return dao.getDailyAverages(from, to)
    }

    override suspend fun insertMood(mood: Mood) {
        dao.insert(mood.toEntity())
    }

    override suspend fun deleteMood(id: Long) {
        dao.delete(id)
    }

    override suspend fun deleteAllMoods() {
        dao.deleteAll()
    }
}
