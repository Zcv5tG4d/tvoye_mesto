package com.example.regina_app.domain.usecase

import com.example.regina_app.domain.repository.MoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject

class GetTodayMoodUseCase @Inject constructor(
    private val repository: MoodRepository
) {
    operator fun invoke(): Flow<Int?> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfDay = cal.timeInMillis

        return repository.getEntriesForDay(startOfDay).map { moods ->
            moods.lastOrNull()?.emojiIndex
        }
    }
}
