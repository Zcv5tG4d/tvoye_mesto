package com.example.regina_app.data.repository

import com.example.regina_app.data.local.dao.CollectionItemDao
import com.example.regina_app.data.mapper.toDomain
import com.example.regina_app.data.mapper.toEntity
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CollectionRepositoryImpl @Inject constructor(
    private val dao: CollectionItemDao
) : CollectionRepository {
    override fun getAllItems(): Flow<List<CollectionItem>> {
        return dao.getAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getLatestItem(): Flow<CollectionItem?> {
        return dao.getLatestItem().map { it?.toDomain() }
    }

    override fun getRecentImages(limit: Int): Flow<List<CollectionItem>> {
        return dao.getRecentImages(limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getItemsByTag(tag: String): Flow<List<CollectionItem>> {
        return dao.getByTag(tag).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun insertItem(item: CollectionItem) {
        dao.insert(item.toEntity())
    }

    override suspend fun getItemById(id: Long): CollectionItem? {
        return dao.getById(id)?.toDomain()
    }

    override suspend fun deleteItem(id: Long) {
        dao.delete(id)
    }

    override suspend fun deleteAllItems() {
        dao.deleteAll()
    }
}
