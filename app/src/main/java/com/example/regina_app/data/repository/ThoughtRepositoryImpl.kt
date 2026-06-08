package com.example.regina_app.data.repository

import com.example.regina_app.data.local.dao.ThoughtDao
import com.example.regina_app.data.mapper.toDomain
import com.example.regina_app.data.mapper.toEntity
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.repository.ThoughtRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ThoughtRepositoryImpl @Inject constructor(
    private val dao: ThoughtDao
) : ThoughtRepository {
    override fun getAllThoughts(): Flow<List<Thought>> {
        return dao.getAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getLatestThought(): Flow<Thought?> {
        return dao.getLatestThought().map { it?.toDomain() }
    }

    override suspend fun insertThought(thought: Thought) {
        dao.insert(thought.toEntity())
    }

    override suspend fun deleteThought(id: Long) {
        dao.delete(id)
    }

    override suspend fun deleteAllThoughts() {
        dao.deleteAll()
    }
}
