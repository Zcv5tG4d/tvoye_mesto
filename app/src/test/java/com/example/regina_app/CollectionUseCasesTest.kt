package com.example.regina_app

import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.repository.CollectionRepository
import com.example.regina_app.domain.usecase.AddCollectionItemUseCase
import com.example.regina_app.domain.usecase.DeleteCollectionItemUseCase
import com.example.regina_app.domain.usecase.GetCollectionUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class CollectionUseCasesTest {

    private lateinit var fakeRepository: FakeCollectionRepository
    private lateinit var getCollectionUseCase: GetCollectionUseCase
    private lateinit var addCollectionItemUseCase: AddCollectionItemUseCase
    private lateinit var deleteCollectionItemUseCase: DeleteCollectionItemUseCase

    @Before
    fun setUp() {
        fakeRepository = FakeCollectionRepository()
        getCollectionUseCase = GetCollectionUseCase(fakeRepository)
        addCollectionItemUseCase = AddCollectionItemUseCase(fakeRepository)
        deleteCollectionItemUseCase = DeleteCollectionItemUseCase(fakeRepository)
    }

    @Test
    fun testAddCollectionItem() = runBlocking {
        addCollectionItemUseCase(
            type = ItemType.IMAGE,
            content = "content/path/image.jpg",
            tag = "summer",
            description = "Some description text about the image"
        )

        assertEquals(1, fakeRepository.items.size)
        val addedItem = fakeRepository.items.first()
        assertEquals(ItemType.IMAGE, addedItem.type)
        assertEquals("content/path/image.jpg", addedItem.content)
        assertEquals("summer", addedItem.tag)
        assertEquals("Some description text about the image", addedItem.description)
        assertTrue(addedItem.createdAt > 0)
    }

    @Test
    fun testDeleteCollectionItem() = runBlocking {
        val item = CollectionItem(
            id = 42L,
            type = ItemType.QUOTE,
            content = "To be or not to be",
            tag = "philosophy",
            description = "Shakespeare Hamlet quote",
            createdAt = 123456789L
        )
        fakeRepository.insertItem(item)
        assertEquals(1, fakeRepository.items.size)

        deleteCollectionItemUseCase(42L)
        assertTrue(fakeRepository.items.isEmpty())
    }

    @Test
    fun testGetCollectionAllItems() = runBlocking {
        val item1 = CollectionItem(1L, ItemType.QUOTE, "Quote 1", "quotes", "desc 1", 100L)
        val item2 = CollectionItem(2L, ItemType.IMAGE, "Image 2", "images", "desc 2", 200L)
        fakeRepository.insertItem(item1)
        fakeRepository.insertItem(item2)

        val items = getCollectionUseCase().first()
        assertEquals(2, items.size)
        assertTrue(items.any { it.id == 1L })
        assertTrue(items.any { it.id == 2L })
    }

    @Test
    fun testGetCollectionFilterByTag() = runBlocking {
        val item1 = CollectionItem(1L, ItemType.QUOTE, "Quote 1", "quotes", "desc 1", 100L)
        val item2 = CollectionItem(2L, ItemType.IMAGE, "Image 2", "images", "desc 2", 200L)
        fakeRepository.insertItem(item1)
        fakeRepository.insertItem(item2)

        val items = getCollectionUseCase("quotes").first()
        assertEquals(1, items.size)
        assertEquals("quotes", items.first().tag)
        assertEquals("Quote 1", items.first().content)
    }

    @Test
    fun testGetItemById() = runBlocking {
        val item = CollectionItem(99L, ItemType.MUSIC, "Song 1", "rock", "desc 3", 300L)
        fakeRepository.insertItem(item)

        val retrieved = fakeRepository.getItemById(99L)
        assertNotNull(retrieved)
        assertEquals(ItemType.MUSIC, retrieved?.type)
        assertEquals("Song 1", retrieved?.content)
        assertEquals("desc 3", retrieved?.description)
    }

    // A fake repository implementation for fast testing
    private class FakeCollectionRepository : CollectionRepository {
        val items = mutableListOf<CollectionItem>()
        private var nextId = 1L

        override fun getAllItems(): Flow<List<CollectionItem>> = flow {
            emit(items.toList())
        }

        override fun getItemsByTag(tag: String): Flow<List<CollectionItem>> = flow {
            emit(items.filter { it.tag == tag })
        }

        override fun getLatestItem(): Flow<CollectionItem?> = flow {
            emit(items.maxByOrNull { it.createdAt })
        }

        override fun getRecentImages(limit: Int): Flow<List<CollectionItem>> = flow {
            emit(items.filter { it.type == ItemType.IMAGE }.sortedByDescending { it.createdAt }.take(limit))
        }

        override suspend fun getItemById(id: Long): CollectionItem? {
            return items.find { it.id == id }
        }

        override suspend fun insertItem(item: CollectionItem) {
            val itemWithId = if (item.id == 0L) {
                item.copy(id = nextId++)
            } else {
                item
            }
            items.removeAll { it.id == itemWithId.id }
            items.add(itemWithId)
        }

        override suspend fun deleteItem(id: Long) {
            items.removeAll { it.id == id }
        }

        override suspend fun deleteAllItems() {
            items.clear()
        }
    }
}
