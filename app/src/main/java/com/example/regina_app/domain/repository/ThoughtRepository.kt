package com.example.regina_app.domain.repository

import com.example.regina_app.domain.model.Thought
import kotlinx.coroutines.flow.Flow

interface ThoughtRepository {
    fun getAllThoughts(): Flow<List<Thought>>
    fun getLatestThought(): Flow<Thought?>
    suspend fun insertThought(thought: Thought)
    suspend fun deleteThought(id: Long)
    suspend fun deleteAllThoughts()
}
