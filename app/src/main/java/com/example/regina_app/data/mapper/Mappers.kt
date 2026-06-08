package com.example.regina_app.data.mapper

import com.example.regina_app.data.local.entity.CollectionItemEntity
import com.example.regina_app.data.local.entity.MoodEntity
import com.example.regina_app.data.local.entity.ThoughtEntity
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.model.Mood
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.model.ChatMessage
import com.example.regina_app.domain.model.MessageAction

fun ThoughtEntity.toDomain(): Thought = Thought(
    id = id,
    text = text,
    createdAt = createdAt
)

fun Thought.toEntity(): ThoughtEntity = ThoughtEntity(
    id = id,
    text = text,
    createdAt = createdAt
)

fun CollectionItemEntity.toDomain(): CollectionItem = CollectionItem(
    id = id,
    type = when (type) {
        "IMAGE" -> ItemType.IMAGE
        "QUOTE" -> ItemType.QUOTE
        "MUSIC" -> ItemType.MUSIC
        else -> ItemType.IMAGE // Безопасный фоллбэк на случай повреждения данных в БД
    },
    content = content,
    tag = tag,
    description = description,
    createdAt = createdAt
)

fun CollectionItem.toEntity(): CollectionItemEntity = CollectionItemEntity(
    id = id,
    type = type.name,
    content = content,
    tag = tag,
    description = description,
    createdAt = createdAt
)

fun MoodEntity.toDomain(): Mood = Mood(
    id = id,
    emojiIndex = emojiIndex,
    timestamp = timestamp,
    date = date
)

fun Mood.toEntity(): MoodEntity = MoodEntity(
    id = id,
    emojiIndex = emojiIndex,
    timestamp = timestamp,
    date = date
)

fun com.example.regina_app.data.local.entity.ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    text = text,
    isUser = isUser,
    timestamp = timestamp,
    suggestedAction = when (suggestedActionType) {
        "ADD_THOUGHT" -> MessageAction.AddThought(suggestedActionPayload ?: "")
        "SET_MOOD" -> MessageAction.SetMood(suggestedActionPayload ?: "")
        else -> null
    },
    isActionExecuted = isActionExecuted
)

fun ChatMessage.toEntity(): com.example.regina_app.data.local.entity.ChatMessageEntity = com.example.regina_app.data.local.entity.ChatMessageEntity(
    id = id,
    text = text,
    isUser = isUser,
    timestamp = timestamp,
    suggestedActionType = when (suggestedAction) {
        is MessageAction.AddThought -> "ADD_THOUGHT"
        is MessageAction.SetMood -> "SET_MOOD"
        else -> null
    },
    suggestedActionPayload = when (val action = suggestedAction) {
        is MessageAction.AddThought -> action.text
        is MessageAction.SetMood -> action.mood
        else -> null
    },
    isActionExecuted = isActionExecuted
)
