package com.example.regina_app.domain.model

sealed class MessageAction {
    data class AddThought(val text: String) : MessageAction()
    data class SetMood(val mood: String) : MessageAction()
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val suggestedAction: MessageAction? = null,
    val isActionExecuted: Boolean = false
)
