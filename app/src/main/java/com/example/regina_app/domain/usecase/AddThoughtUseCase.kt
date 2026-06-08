package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.repository.ThoughtRepository
import javax.inject.Inject

class AddThoughtUseCase @Inject constructor(
    private val repository: ThoughtRepository
) {
    suspend operator fun invoke(text: String) {
        val thought = Thought(
            text = text,
            createdAt = System.currentTimeMillis()
        )
        repository.insertThought(thought)
    }
}
