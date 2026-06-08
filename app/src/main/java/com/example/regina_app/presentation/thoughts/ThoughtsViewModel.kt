package com.example.regina_app.presentation.thoughts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.usecase.AddThoughtUseCase
import com.example.regina_app.domain.usecase.DeleteThoughtUseCase
import com.example.regina_app.domain.usecase.GetThoughtsUseCase
import com.example.regina_app.domain.usecase.GetTodayMoodUseCase
import com.example.regina_app.domain.usecase.UpdateThoughtUseCase
import com.example.regina_app.domain.model.EmojiScale
import com.example.regina_app.domain.repository.DainsleifRepository
import com.example.regina_app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThoughtsViewModel @Inject constructor(
    private val getThoughtsUseCase: GetThoughtsUseCase,
    private val addThoughtUseCase: AddThoughtUseCase,
    private val deleteThoughtUseCase: DeleteThoughtUseCase,
    private val updateThoughtUseCase: UpdateThoughtUseCase,
    private val getTodayMoodUseCase: GetTodayMoodUseCase,
    private val dainsleifRepository: DainsleifRepository
) : ViewModel() {

    private val _dainsleifResponse = MutableStateFlow<UiState<String>?>(null)
    val dainsleifResponse = _dainsleifResponse.asStateFlow()

    private val _todayMood = MutableStateFlow<String?>(null)
    val todayMood: StateFlow<String?> = _todayMood.asStateFlow()

    private val _selectedStartDate = MutableStateFlow<Long?>(null)
    val selectedStartDate: StateFlow<Long?> = _selectedStartDate.asStateFlow()

    private val _selectedEndDate = MutableStateFlow<Long?>(null)
    val selectedEndDate: StateFlow<Long?> = _selectedEndDate.asStateFlow()

    private val _selectedSortOptions = MutableStateFlow<List<ThoughtSortOption>>(listOf(ThoughtSortOption.DATE_DESC))
    val selectedSortOptions: StateFlow<List<ThoughtSortOption>> = _selectedSortOptions.asStateFlow()

    fun toggleSortOption(option: ThoughtSortOption) {
        val result = _selectedSortOptions.value.toMutableList()
        if (result.contains(option)) {
            result.remove(option)
            if (result.isEmpty()) {
                result.add(ThoughtSortOption.DATE_DESC)
            }
        } else {
            // Исключаем одновременное включение конфликтующих пунктов
            when (option) {
                ThoughtSortOption.DATE_DESC -> result.remove(ThoughtSortOption.DATE_ASC)
                ThoughtSortOption.DATE_ASC -> result.remove(ThoughtSortOption.DATE_DESC)
                ThoughtSortOption.LENGTH_DESC -> result.remove(ThoughtSortOption.LENGTH_ASC)
                ThoughtSortOption.LENGTH_ASC -> result.remove(ThoughtSortOption.LENGTH_DESC)
            }
            result.add(option)
        }
        _selectedSortOptions.value = result
    }

    fun selectDateRange(start: Long?, end: Long?) {
        _selectedStartDate.value = start
        _selectedEndDate.value = end
    }

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            getTodayMoodUseCase().collect { index ->
                _todayMood.value = index?.let { idx ->
                    EmojiScale.entries.getOrNull(idx - 1)?.label
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            delay(800) // Имитация обновления для UI фидбека
            _isRefreshing.value = false
        }
    }

    val uiState: StateFlow<UiState<List<Thought>>> = kotlinx.coroutines.flow.combine(
        _selectedStartDate,
        _selectedEndDate,
        _selectedSortOptions,
        getThoughtsUseCase()
    ) { startDateVal, endDateVal, sortOptions, list ->
        val filteredList = if (startDateVal != null) {
            val zoneId = java.time.ZoneId.systemDefault()
            val startLocalDate = java.time.Instant.ofEpochMilli(startDateVal)
                .atZone(zoneId)
                .toLocalDate()
            val endLocalDate = if (endDateVal != null) {
                java.time.Instant.ofEpochMilli(endDateVal)
                    .atZone(zoneId)
                    .toLocalDate()
            } else {
                startLocalDate
            }
            
            // Преобразуем границы дней один раз перед фильтрацией hot loop
            val startOfDayMillis = startLocalDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val endOfDayMillis = endLocalDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
            
            // Сверхбыстрая фильтрация по примитивным числам Long без аллокаций
            list.filter { thought ->
                thought.createdAt in startOfDayMillis..endOfDayMillis
            }
        } else {
            list
        }

        val sortedList = if (sortOptions.isNotEmpty()) {
            var comparator: Comparator<Thought>? = null
            for (option in sortOptions) {
                val currentComparator = when (option) {
                    ThoughtSortOption.DATE_DESC -> compareByDescending<Thought> { it.createdAt }
                    ThoughtSortOption.DATE_ASC -> compareBy<Thought> { it.createdAt }
                    ThoughtSortOption.LENGTH_DESC -> compareByDescending<Thought> { it.text.length }
                    ThoughtSortOption.LENGTH_ASC -> compareBy<Thought> { it.text.length }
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

        UiState.Success(sortedList) as UiState<List<Thought>>
    }
    .catch { emit(UiState.Error(it.message ?: "Unknown error")) }
    .flowOn(Dispatchers.IO) // Выполняем фильтрацию и сортировку во внешнем I/O потоке
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UiState.Loading
    )

    fun addThought(text: String) {
        viewModelScope.launch {
            addThoughtUseCase(text)
        }
    }

    fun deleteThought(id: Long) {
        viewModelScope.launch {
            deleteThoughtUseCase(id)
        }
    }

    fun updateThought(thought: Thought) {
        viewModelScope.launch {
            updateThoughtUseCase(thought)
        }
    }

    fun askDainsleif(thoughtText: String) {
        viewModelScope.launch {
            _dainsleifResponse.value = UiState.Loading
            val cleanedText = cleanDainsleifFrame(thoughtText)
            dainsleifRepository.getResponse(cleanedText, _todayMood.value)
                .catch { _dainsleifResponse.value = UiState.Error(it.message ?: "Error connecting to Dainsleif") }
                .collect { _dainsleifResponse.value = UiState.Success(it) }
        }
    }

    private fun cleanDainsleifFrame(text: String): String {
        val startIndex = text.indexOf("«")
        val endIndex = text.lastIndexOf("»")
        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            val inner = text.substring(startIndex + 1, endIndex).trim()
            if (inner.isNotBlank()) return inner
        }
        
        val firstQuote = text.indexOf("\"")
        val lastQuote = text.lastIndexOf("\"")
        if (firstQuote != -1 && lastQuote != -1 && lastQuote > firstQuote) {
            val inner = text.substring(firstQuote + 1, lastQuote).trim()
            if (inner.isNotBlank()) return inner
        }
        return text
    }

    fun clearDainsleifResponse() {
        _dainsleifResponse.value = null
    }
}

enum class ThoughtSortOption(val title: String) {
    DATE_DESC("По дате (новые)"),
    DATE_ASC("По дате (старые)"),
    LENGTH_DESC("По длине (длинные)"),
    LENGTH_ASC("По длине (короткие)")
}
