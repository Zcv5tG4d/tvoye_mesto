package com.example.regina_app.domain.repository

import com.example.regina_app.domain.model.CollectionItem
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    fun getAllItems(): Flow<List<CollectionItem>>
    fun getLatestItem(): Flow<CollectionItem?>
    fun getRecentImages(limit: Int): Flow<List<CollectionItem>>
    fun getItemsByTag(tag: String): Flow<List<CollectionItem>>
    suspend fun getItemById(id: Long): CollectionItem?
    suspend fun insertItem(item: CollectionItem)
    suspend fun deleteItem(id: Long)
    suspend fun deleteAllItems()
}
