package com.example.regina_app.domain.usecase

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.regina_app.domain.repository.MoodRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class DeleteTodayMoodUseCase @Inject constructor(
    private val repository: MoodRepository
) {
    @RequiresApi(Build.VERSION_CODES.O)
    suspend operator fun invoke() {
        val todayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val entries = repository.getEntriesForDay(todayStart).first()
        entries.lastOrNull()?.let { lastMood ->
            repository.deleteMood(lastMood.id)
        }
    }
}
