package com.example.regina_app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.regina_app.data.local.entity.ThoughtEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ThoughtDao {
    @Query("SELECT * FROM thoughts ORDER BY createdAt DESC")
    fun getAll(): Flow<List<ThoughtEntity>>

    @Query("SELECT * FROM thoughts ORDER BY createdAt DESC LIMIT 1")
    fun getLatestThought(): Flow<ThoughtEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(thought: ThoughtEntity)

    @Query("DELETE FROM thoughts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM thoughts")
    suspend fun deleteAll()
}
