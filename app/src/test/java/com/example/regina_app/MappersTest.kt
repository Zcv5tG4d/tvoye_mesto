package com.example.regina_app

import com.example.regina_app.data.local.entity.CollectionItemEntity
import com.example.regina_app.data.local.entity.MoodEntity
import com.example.regina_app.data.local.entity.ThoughtEntity
import com.example.regina_app.data.mapper.toDomain
import com.example.regina_app.data.mapper.toEntity
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.model.Mood
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.data.local.entity.ChatMessageEntity
import com.example.regina_app.domain.model.ChatMessage
import com.example.regina_app.domain.model.MessageAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MappersTest {

    @Test
    fun testThoughtMapping() {
        val entity = ThoughtEntity(id = 10L, text = "Thought test", createdAt = 1000L)
        val domain = entity.toDomain()

        assertEquals(entity.id, domain.id)
        assertEquals(entity.text, domain.text)
        assertEquals(entity.createdAt, domain.createdAt)

        val mappedEntity = domain.toEntity()
        assertEquals(domain.id, mappedEntity.id)
        assertEquals(domain.text, mappedEntity.text)
        assertEquals(domain.createdAt, mappedEntity.createdAt)
    }

    @Test
    fun testCollectionItemMapping() {
        val entity = CollectionItemEntity(
            id = 5L,
            type = "IMAGE",
            content = "image.png",
            tag = "mood",
            description = "Some description text",
            createdAt = 2000L
        )
        val domain = entity.toDomain()

        assertEquals(entity.id, domain.id)
        assertEquals(ItemType.IMAGE, domain.type)
        assertEquals(entity.content, domain.content)
        assertEquals(entity.tag, domain.tag)
        assertEquals(entity.description, domain.description)
        assertEquals(entity.createdAt, domain.createdAt)

        val mappedEntity = domain.toEntity()
        assertEquals(domain.id, mappedEntity.id)
        assertEquals(domain.type.name, mappedEntity.type)
        assertEquals(domain.content, mappedEntity.content)
        assertEquals(domain.tag, mappedEntity.tag)
        assertEquals(domain.description, mappedEntity.description)
        assertEquals(domain.createdAt, mappedEntity.createdAt)
    }

    @Test
    fun testCollectionItemFallback() {
        val entity = CollectionItemEntity(
            id = 7L,
            type = "UNKNOWN_TYPE_STRING",
            content = "some_content",
            tag = "test",
            description = "desc",
            createdAt = 3000L
        )
        val domain = entity.toDomain()

        // Check fallback type defaults to ItemType.IMAGE
        assertEquals(ItemType.IMAGE, domain.type)
    }

    @Test
    fun testMoodMapping() {
        val dateEpoch = 1716854400000L // 2026-05-28 epoch millis
        val entity = MoodEntity(id = 3L, emojiIndex = 4, timestamp = 9999L, date = dateEpoch)
        val domain = entity.toDomain()

        assertEquals(entity.id, domain.id)
        assertEquals(entity.emojiIndex, domain.emojiIndex)
        assertEquals(entity.timestamp, domain.timestamp)
        assertEquals(entity.date, domain.date)

        val mappedEntity = domain.toEntity()
        assertEquals(domain.id, mappedEntity.id)
        assertEquals(domain.emojiIndex, mappedEntity.emojiIndex)
        assertEquals(domain.timestamp, mappedEntity.timestamp)
        assertEquals(domain.date, mappedEntity.date)
    }

    @Test
    fun testChatMessageMapping() {
        val entityAddThought = ChatMessageEntity(
            id = "msg1",
            text = "Shall I add a thought?",
            isUser = false,
            timestamp = 12345L,
            suggestedActionType = "ADD_THOUGHT",
            suggestedActionPayload = "My lovely new thought",
            isActionExecuted = false
        )
        val domainAddThought = entityAddThought.toDomain()
        
        assertEquals("msg1", domainAddThought.id)
        assertEquals("Shall I add a thought?", domainAddThought.text)
        assertEquals(false, domainAddThought.isUser)
        assertEquals(12345L, domainAddThought.timestamp)
        assertTrue(domainAddThought.suggestedAction is MessageAction.AddThought)
        assertEquals("My lovely new thought", (domainAddThought.suggestedAction as MessageAction.AddThought).text)
        assertEquals(false, domainAddThought.isActionExecuted)

        val entitySetMood = ChatMessageEntity(
            id = "msg2",
            text = "Shall we feel quiet?",
            isUser = false,
            timestamp = 12346L,
            suggestedActionType = "SET_MOOD",
            suggestedActionPayload = "тихо",
            isActionExecuted = true
        )
        val domainSetMood = entitySetMood.toDomain()

        assertEquals("msg2", domainSetMood.id)
        assertTrue(domainSetMood.suggestedAction is MessageAction.SetMood)
        assertEquals("тихо", (domainSetMood.suggestedAction as MessageAction.SetMood).mood)
        assertEquals(true, domainSetMood.isActionExecuted)

        // Test domain-to-entity mapping
        val backToEntity = domainAddThought.toEntity()
        assertEquals(entityAddThought.id, backToEntity.id)
        assertEquals(entityAddThought.text, backToEntity.text)
        assertEquals(entityAddThought.isUser, backToEntity.isUser)
        assertEquals(entityAddThought.timestamp, backToEntity.timestamp)
        assertEquals(entityAddThought.suggestedActionType, backToEntity.suggestedActionType)
        assertEquals(entityAddThought.suggestedActionPayload, backToEntity.suggestedActionPayload)
        assertEquals(entityAddThought.isActionExecuted, backToEntity.isActionExecuted)
    }
}
