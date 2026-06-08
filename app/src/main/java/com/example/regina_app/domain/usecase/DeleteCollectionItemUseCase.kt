package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.repository.CollectionRepository
import javax.inject.Inject

class DeleteCollectionItemUseCase @Inject constructor(
    private val repository: CollectionRepository
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteItem(id)
    }
}
