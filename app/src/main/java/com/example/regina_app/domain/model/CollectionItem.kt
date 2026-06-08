package com.example.regina_app.domain.model

data class CollectionItem(
    val id: Long = 0,
    val type: ItemType,
    val content: String,
    val tag: String,
    val description: String = "",
    val createdAt: Long
)

enum class ItemType {
    QUOTE, IMAGE, MUSIC
}
