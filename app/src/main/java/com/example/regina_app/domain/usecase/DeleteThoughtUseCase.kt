package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.repository.ThoughtRepository
import javax.inject.Inject

class DeleteThoughtUseCase @Inject constructor(
    private val repository: ThoughtRepository
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteThought(id)
    }
}
