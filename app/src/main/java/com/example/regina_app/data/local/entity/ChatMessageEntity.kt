package com.example.regina_app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long,
    val suggestedActionType: String?,
    val suggestedActionPayload: String?,
    val isActionExecuted: Boolean
)
