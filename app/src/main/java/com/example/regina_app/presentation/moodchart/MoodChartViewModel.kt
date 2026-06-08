package com.example.regina_app.presentation.moodchart

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.regina_app.domain.model.MoodPoint
import com.example.regina_app.domain.model.MoodEntry
import com.example.regina_app.domain.usecase.GetMonthlyMoodChartUseCase
import com.example.regina_app.domain.usecase.GetDayMoodEntriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.launch

enum class TabType { MONTH, DAY }

data class MoodChartUiState(
    val monthlyPoints: List<MoodPoint> = emptyList(),
    val dailyEntries: List<MoodEntry> = emptyList(),
    val selectedDate: LocalDate,
    val selectedMonthlyPoint: MoodPoint? = null,
    val selectedDailyEntry: MoodEntry? = null,
    val tabType: TabType = TabType.MONTH,
    val isLoading: Boolean = true
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RequiresApi(Build.VERSION_CODES.O)
@HiltViewModel
class MoodChartViewModel @Inject constructor(
    private val getMonthlyMoodChartUseCase: GetMonthlyMoodChartUseCase,
    private val getDayMoodEntriesUseCase: GetDayMoodEntriesUseCase
) : ViewModel() {

    private val _tabType = MutableStateFlow(TabType.MONTH)
    val tabType = _tabType.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate = _selectedDate.asStateFlow()

    private val _selectedMonthlyPoint = MutableStateFlow<MoodPoint?>(null)
    val selectedMonthlyPoint = _selectedMonthlyPoint.asStateFlow()

    private val _selectedDailyEntry = MutableStateFlow<MoodEntry?>(null)
    val selectedDailyEntry = _selectedDailyEntry.asStateFlow()

    init {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            combine(
                getMonthlyMoodChartUseCase(),
                _selectedMonthlyPoint
            ) { monthlyPoints, selectedMonth ->
                Pair(monthlyPoints, selectedMonth)
            }.collect { (monthlyPoints, selectedMonth) ->
                if (selectedMonth != null && monthlyPoints.none { it.date == selectedMonth.date }) {
                    _selectedMonthlyPoint.value = null
                }
            }
        }

        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            combine(
                _selectedDate.flatMapLatest { getDayMoodEntriesUseCase(it) },
                _selectedDailyEntry
            ) { dailyEntries, selectedDay ->
                Pair(dailyEntries, selectedDay)
            }.collect { (dailyEntries, selectedDay) ->
                if (selectedDay != null && dailyEntries.none { it.timestamp == selectedDay.timestamp }) {
                    _selectedDailyEntry.value = null
                }
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<MoodChartUiState> = combine(
        getMonthlyMoodChartUseCase(),
        _selectedDate.flatMapLatest { getDayMoodEntriesUseCase(it) },
        _tabType,
        _selectedDate,
        _selectedMonthlyPoint,
        _selectedDailyEntry
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        val monthlyPoints = array[0] as List<MoodPoint>
        @Suppress("UNCHECKED_CAST")
        val dailyEntries = array[1] as List<MoodEntry>
        val tab = array[2] as TabType
        val date = array[3] as LocalDate
        val selectedMonth = array[4] as MoodPoint?
        val selectedDay = array[5] as MoodEntry?

        MoodChartUiState(
            monthlyPoints = monthlyPoints,
            dailyEntries = dailyEntries,
            selectedDate = date,
            selectedMonthlyPoint = selectedMonth,
            selectedDailyEntry = selectedDay,
            tabType = tab,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = MoodChartUiState(selectedDate = LocalDate.now())
    )

    fun setTabType(tab: TabType) {
        _tabType.value = tab
        clearSelections()
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        clearSelections()
    }

    fun selectMonthlyPoint(point: MoodPoint?) {
        _selectedMonthlyPoint.value = point
    }

    fun selectDailyEntry(entry: MoodEntry?) {
        _selectedDailyEntry.value = entry
    }

    fun clearSelections() {
        _selectedMonthlyPoint.value = null
        _selectedDailyEntry.value = null
    }
}
