package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.repository.ThoughtRepository
import javax.inject.Inject

class UpdateThoughtUseCase @Inject constructor(
    private val repository: ThoughtRepository
) {
    suspend operator fun invoke(thought: Thought) {
        repository.insertThought(thought)
    }
}
