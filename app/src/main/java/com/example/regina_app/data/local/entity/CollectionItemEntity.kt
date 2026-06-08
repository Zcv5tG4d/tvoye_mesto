package com.example.regina_app.data.local.entity
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "collection_items",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["tag"])
    ]
)
data class CollectionItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // QUOTE/IMAGE/MUSIC
    val content: String,
    val tag: String,
    @ColumnInfo(defaultValue = "") val description: String = "",
    val createdAt: Long
)
