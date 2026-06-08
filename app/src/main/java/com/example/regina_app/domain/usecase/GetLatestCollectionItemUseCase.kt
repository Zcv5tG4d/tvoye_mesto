package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetLatestCollectionItemUseCase @Inject constructor(
    private val repository: CollectionRepository
) {
    operator fun invoke(): Flow<CollectionItem?> = repository.getLatestItem()
}
