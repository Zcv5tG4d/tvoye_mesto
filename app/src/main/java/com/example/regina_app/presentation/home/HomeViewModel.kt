package com.example.regina_app.presentation.home

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.model.MoodPoint
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.usecase.GetLatestThoughtUseCase
import com.example.regina_app.domain.usecase.GetLatestCollectionItemUseCase
import com.example.regina_app.domain.usecase.GetRecentImagesUseCase
import com.example.regina_app.domain.usecase.GetTodayMoodUseCase
import com.example.regina_app.domain.usecase.GetWeeklyMoodUseCase
import com.example.regina_app.domain.usecase.AddMoodUseCase
import com.example.regina_app.domain.usecase.DeleteTodayMoodUseCase
import com.example.regina_app.domain.repository.DainsleifRepository
import com.example.regina_app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeState(
    val selectedMoodIndex: Int? = null,
    val lastItem: Any? = null,
    val recentImages: List<CollectionItem> = emptyList(),
    val weeklyMood: List<MoodPoint> = emptyList()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getTodayMoodUseCase: GetTodayMoodUseCase,
    private val addMoodUseCase: AddMoodUseCase,
    private val getLatestThoughtUseCase: GetLatestThoughtUseCase,
    private val getLatestCollectionItemUseCase: GetLatestCollectionItemUseCase,
    private val getRecentImagesUseCase: GetRecentImagesUseCase,
    private val getWeeklyMoodUseCase: GetWeeklyMoodUseCase,
    private val deleteTodayMoodUseCase: DeleteTodayMoodUseCase,
    private val dainsleifRepository: DainsleifRepository
) : ViewModel() {

    private val _dainsleifResponse = MutableStateFlow<UiState<String>?>(null)
    val dainsleifResponse = _dainsleifResponse.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    val uiState: StateFlow<UiState<HomeState>> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        combine(
            getTodayMoodUseCase(),
            getLatestThoughtUseCase(),
            getLatestCollectionItemUseCase(),
            getRecentImagesUseCase(4),
            getWeeklyMoodUseCase()
        ) { moodIndex, latestThought, latestCollection, recentImages, weekly ->
            try {
                val lastItem = when {
                    latestThought != null && latestCollection != null -> {
                        if (latestThought.createdAt > latestCollection.createdAt) latestThought else latestCollection
                    }
                    latestThought != null -> latestThought
                    else -> latestCollection
                }

                UiState.Success(
                    HomeState(
                        selectedMoodIndex = moodIndex,
                        lastItem = lastItem,
                        recentImages = recentImages,
                        weeklyMood = weekly
                    )
                )
            } catch (e: Exception) {
                UiState.Error(e.message ?: "Unknown error")
            }
        }
    } else {
        combine(
            getTodayMoodUseCase(),
            getLatestThoughtUseCase(),
            getLatestCollectionItemUseCase(),
            getRecentImagesUseCase(4)
        ) { moodIndex, latestThought, latestCollection, recentImages ->
            val lastItem = when {
                latestThought != null && latestCollection != null -> {
                    if (latestThought.createdAt > latestCollection.createdAt) latestThought else latestCollection
                }
                latestThought != null -> latestThought
                else -> latestCollection
            }

            UiState.Success(
                HomeState(
                    selectedMoodIndex = moodIndex,
                    lastItem = lastItem,
                    recentImages = recentImages
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UiState.Loading
    )

    fun onMoodSelected(emojiIndex: Int) {
        viewModelScope.launch {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                addMoodUseCase(emojiIndex)
            }
        }
    }

    fun deleteTodayMood() {
        viewModelScope.launch {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                deleteTodayMoodUseCase()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            kotlinx.coroutines.delay(800)
            _isRefreshing.value = false
        }
    }

    fun askDainsleif(lastItem: Any?, mood: String?) {
        viewModelScope.launch {
            _dainsleifResponse.value = UiState.Loading
            val promptText = when (lastItem) {
                is Thought -> lastItem.text
                is CollectionItem -> {
                    when (lastItem.type) {
                        ItemType.IMAGE -> {
                            val tagText = if (lastItem.tag.isNotBlank()) " с тегом: #${lastItem.tag}" else ""
                            val descText = if (lastItem.description.isNotBlank()) " и описанием: \"${lastItem.description}\"" else ""
                            "Добавлен новый образ$tagText$descText"
                        }
                        ItemType.QUOTE -> "Добавлена новая цитата: \"${lastItem.content}\"${if (lastItem.tag.isNotBlank()) " с тегом: #${lastItem.tag}" else ""}"
                        ItemType.MUSIC -> "Добавлена новая музыка: \"${lastItem.description}\"${if (lastItem.tag.isNotBlank()) " с тегом: #${lastItem.tag}" else ""}"
                    }
                }
                else -> "Приветственное слово хранителя Regina"
            }
            dainsleifRepository.getResponse(promptText, mood)
                .catch { _dainsleifResponse.value = UiState.Error(it.message ?: "Error connecting to Dainsleif") }
                .collect { _dainsleifResponse.value = UiState.Success(it) }
        }
    }

    fun clearDainsleifResponse() {
        _dainsleifResponse.value = null
    }
}
