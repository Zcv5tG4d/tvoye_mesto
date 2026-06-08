package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.repository.CollectionRepository
import javax.inject.Inject

class AddCollectionItemUseCase @Inject constructor(
    private val repository: CollectionRepository
) {
    suspend operator fun invoke(type: ItemType, content: String, tag: String, description: String = "") {
        val item = CollectionItem(
            type = type,
            content = content,
            tag = tag,
            description = description,
            createdAt = System.currentTimeMillis()
        )
        repository.insertItem(item)
    }
}
