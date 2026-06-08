package com.example.regina_app.domain.usecase

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.regina_app.domain.model.EmojiScale
import com.example.regina_app.domain.model.Mood
import com.example.regina_app.domain.model.MoodEntry
import com.example.regina_app.domain.repository.MoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class GetDayMoodEntriesUseCase @Inject constructor(
    private val repository: MoodRepository
) {
    @RequiresApi(Build.VERSION_CODES.O)
    operator fun invoke(localDate: LocalDate): Flow<List<MoodEntry>> {
        val zone = ZoneId.systemDefault()
        val dayStart = localDate.atStartOfDay(zone).toInstant().toEpochMilli()
        
        return repository.getEntriesForDay(dayStart).map { moods ->
            moods.map { mood ->
                val sanitizedIndex = mood.emojiIndex.coerceIn(1, 10)
                val emojiItem = EmojiScale.entries.getOrNull(sanitizedIndex - 1)
                MoodEntry(
                    id = mood.id,
                    emojiIndex = sanitizedIndex,
                    emoji = emojiItem?.emoji ?: "",
                    label = emojiItem?.label ?: "",
                    timestamp = mood.timestamp,
                    date = localDate
                )
            }
        }
    }
}
