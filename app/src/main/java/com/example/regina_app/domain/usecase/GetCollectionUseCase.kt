package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCollectionUseCase @Inject constructor(
    private val repository: CollectionRepository
) {
    operator fun invoke(tag: String? = null): Flow<List<CollectionItem>> {
        // SQL-фильтрация на уровне БД — не загружаем лишние данные в память
        return if (tag == null) {
            repository.getAllItems()
        } else {
            repository.getItemsByTag(tag)
        }
    }
}
