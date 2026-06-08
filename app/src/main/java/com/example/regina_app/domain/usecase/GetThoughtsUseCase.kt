package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.repository.ThoughtRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetThoughtsUseCase @Inject constructor(
    private val repository: ThoughtRepository
) {
    operator fun invoke(): Flow<List<Thought>> = repository.getAllThoughts()
}
