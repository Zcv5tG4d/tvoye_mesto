package com.example.regina_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.regina_app.data.local.entity.CollectionItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionItemDao {
    @Query("SELECT * FROM collection_items ORDER BY createdAt DESC")
    fun getAll(): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM collection_items ORDER BY createdAt DESC LIMIT 1")
    fun getLatestItem(): Flow<CollectionItemEntity?>

    @Query("SELECT * FROM collection_items WHERE type = 'IMAGE' ORDER BY createdAt DESC LIMIT :limit")
    fun getRecentImages(limit: Int): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM collection_items WHERE tag = :tag ORDER BY createdAt DESC")
    fun getByTag(tag: String): Flow<List<CollectionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CollectionItemEntity)

    @Query("SELECT * FROM collection_items WHERE id = :id")
    suspend fun getById(id: Long): CollectionItemEntity?

    @Query("DELETE FROM collection_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM collection_items")
    suspend fun deleteAll()
}
