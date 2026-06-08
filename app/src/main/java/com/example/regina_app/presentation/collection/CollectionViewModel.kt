package com.example.regina_app.presentation.collection

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.usecase.AddCollectionItemUseCase
import com.example.regina_app.domain.usecase.DeleteCollectionItemUseCase
import com.example.regina_app.domain.usecase.GetCollectionUseCase
import com.example.regina_app.util.ImageStorage
import com.example.regina_app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch




@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CollectionViewModel @Inject constructor(
    private val getCollectionUseCase: GetCollectionUseCase,
    private val addCollectionItemUseCase: AddCollectionItemUseCase,
    private val deleteCollectionItemUseCase: DeleteCollectionItemUseCase,
    private val collectionRepository: com.example.regina_app.domain.repository.CollectionRepository,
    private val imageStorage: ImageStorage
) : ViewModel() {

    private val fileSizeCache = java.util.concurrent.ConcurrentHashMap<String, Long>()

    private val _selectedTags = MutableStateFlow<List<String>>(listOf("всё"))
    val selectedTags: StateFlow<List<String>> = _selectedTags.asStateFlow()

    private val _selectedSortOptions = MutableStateFlow<List<SortOption>>(listOf(SortOption.DATE_DESC))
    val selectedSortOptions: StateFlow<List<SortOption>> = _selectedSortOptions.asStateFlow()

    private val _selectedStartDate = MutableStateFlow<Long?>(null)
    val selectedStartDate: StateFlow<Long?> = _selectedStartDate.asStateFlow()

    private val _selectedEndDate = MutableStateFlow<Long?>(null)
    val selectedEndDate: StateFlow<Long?> = _selectedEndDate.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    fun selectDateRange(start: Long?, end: Long?) {
        _selectedStartDate.value = start
        _selectedEndDate.value = end
    }

    fun toggleSortOption(option: SortOption) {
        val result = _selectedSortOptions.value.toMutableList()
        if (result.contains(option)) {
            result.remove(option)
            if (result.isEmpty()) {
                result.add(SortOption.DATE_DESC)
            }
        } else {
            // Исключаем одновременное включение конфликтующих пунктов
            when (option) {
                SortOption.DATE_DESC -> result.remove(SortOption.DATE_ASC)
                SortOption.DATE_ASC -> result.remove(SortOption.DATE_DESC)
                SortOption.SIZE_DESC -> result.remove(SortOption.SIZE_ASC)
                SortOption.SIZE_ASC -> result.remove(SortOption.SIZE_DESC)
                SortOption.TAG_ASC -> {}
            }
            result.add(option)
        }
        _selectedSortOptions.value = result
    }

    val uiState: StateFlow<UiState<List<CollectionItem>>> = combine(
        _selectedTags,
        _selectedSortOptions,
        _selectedStartDate,
        _selectedEndDate,
        getCollectionUseCase()
    ) { tags, sortOptions, startDateVal, endDateVal, list ->
        var filteredList = if (tags.contains("всё") || tags.contains("коллажи") || tags.isEmpty()) {
            list
        } else {
            list.filter { item ->
                (tags.contains("образы") && item.type == ItemType.IMAGE) ||
                (tags.contains("цитаты") && item.type == ItemType.QUOTE) ||
                (tags.contains("музыка") && item.type == ItemType.MUSIC)
            }
        }

        // Фильтрация по временному диапазону (периоду) дат
        if (startDateVal != null) {
            val zoneId = ZoneId.systemDefault()
            val startLocalDate = Instant.ofEpochMilli(startDateVal)
                .atZone(zoneId)
                .toLocalDate()
            val endLocalDate = if (endDateVal != null) {
                Instant.ofEpochMilli(endDateVal)
                    .atZone(zoneId)
                    .toLocalDate()
            } else {
                startLocalDate
            }
            
            // Преобразуем границы дней один раз перед фильтрацией hot loop
            val startOfDayMillis = startLocalDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val endOfDayMillis = endLocalDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
            
            // Сверхбыстрая фильтрация по примитивным числам Long без аллокаций
            filteredList = filteredList.filter { item ->
                item.createdAt in startOfDayMillis..endOfDayMillis
            }
        }
        
        val sortedList = if (sortOptions.isNotEmpty()) {
            val hasSizeSort = sortOptions.any { it == SortOption.SIZE_DESC || it == SortOption.SIZE_ASC }
            val sizesMap = if (hasSizeSort) {
                filteredList.associate { it.id to getItemSize(it) }
            } else {
                emptyMap()
            }
            
            var comparator: Comparator<CollectionItem>? = null
            for (option in sortOptions) {
                val currentComparator = when (option) {
                    SortOption.DATE_DESC -> compareByDescending<CollectionItem> { it.createdAt }
                    SortOption.DATE_ASC -> compareBy<CollectionItem> { it.createdAt }
                    SortOption.TAG_ASC -> compareBy<CollectionItem> { it.tag }
                    SortOption.SIZE_DESC -> compareByDescending<CollectionItem> { sizesMap[it.id] ?: 0L }
                    SortOption.SIZE_ASC -> compareBy<CollectionItem> { sizesMap[it.id] ?: 0L }
                }
                comparator = if (comparator == null) {
                    currentComparator
                } else {
                    comparator.then(currentComparator)
                }
            }
            if (comparator != null) filteredList.sortedWith(comparator) else filteredList
        } else {
            filteredList
        }
        UiState.Success(sortedList) as UiState<List<CollectionItem>>
    }
    .catch { emit(UiState.Error(it.message ?: "Unknown error")) }
    .flowOn(Dispatchers.IO)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UiState.Loading
    )

    private fun getItemSize(item: CollectionItem): Long {
        if (item.type == ItemType.IMAGE && item.content.startsWith("/")) {
            val cached = fileSizeCache[item.content]
            if (cached != null) return cached
            try {
                val file = java.io.File(item.content)
                if (file.exists() && file.isFile) {
                    val len = file.length()
                    fileSizeCache[item.content] = len
                    return len
                }
            } catch (_: Exception) {}
        }
        return item.content.length.toLong()
    }

    fun toggleTag(tag: String) {
        if (tag == "всё") {
            _selectedTags.value = listOf("всё")
            return
        }
        if (tag == "коллажи") {
            _selectedTags.value = listOf("коллажи")
            return
        }
        
        val current = _selectedTags.value.toMutableList()
        current.remove("всё")
        current.remove("коллажи")
        
        if (current.contains(tag)) {
            current.remove(tag)
        } else {
            current.add(tag)
        }
        
        val specificTags = listOf("образы", "цитаты", "музыка")
        if (current.isEmpty() || current.containsAll(specificTags)) {
            _selectedTags.value = listOf("всё")
        } else {
            _selectedTags.value = current
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            delay(800)
            _isRefreshing.value = false
        }
    }

    fun addItem(type: ItemType, content: String, tag: String, description: String = "") {
        viewModelScope.launch {
            val finalContent = if (type == ItemType.IMAGE && content.isNotBlank()) {
                try {
                    // Копируем изображение из временного URI во внутреннее хранилище
                    imageStorage.saveImage((content).toUri())
                } catch (e: Exception) {
                    android.util.Log.e("CollectionVM", "Failed to save image", e)
                    content // Фоллбэк на оригинальный URI
                }
            } else {
                content
            }
            addCollectionItemUseCase(type, finalContent, tag, description)
        }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            // Перед удалением из БД — удаляем файл изображения с диска
            try {
                val item = collectionRepository.getItemById(id)
                if (item != null && item.type == ItemType.IMAGE) {
                    imageStorage.deleteImage(item.content)
                }
            } catch (e: Exception) {
                android.util.Log.e("CollectionVM", "Failed to delete image file", e)
            }
            deleteCollectionItemUseCase(id)
        }
    }

    fun updateItem(item: CollectionItem) {
        viewModelScope.launch {
            collectionRepository.insertItem(item)
        }
    }

    suspend fun selectFilterForItemId(itemId: Long): CollectionItem? {
        val item = collectionRepository.getItemById(itemId)
        if (item != null) {
            val filterTag = when (item.type) {
                ItemType.QUOTE -> "цитаты"
                ItemType.IMAGE -> "образы"
                ItemType.MUSIC -> "музыка"
            }
            _selectedTags.value = listOf(filterTag)
        }
        return item
    }
}

enum class SortOption(val title: String) {
    DATE_DESC("По дате (новые)"),
    DATE_ASC("По дате (старые)"),
    TAG_ASC("По тегам (А-Я)"),
    SIZE_DESC("По размеру (большие)"),
    SIZE_ASC("По размеру (маленькие)")
}
