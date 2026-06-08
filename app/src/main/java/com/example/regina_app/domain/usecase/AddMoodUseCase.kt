package com.example.regina_app.domain.usecase

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.regina_app.domain.model.Mood
import com.example.regina_app.domain.repository.MoodRepository
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class AddMoodUseCase @Inject constructor(
    private val repository: MoodRepository
) {
    @RequiresApi(Build.VERSION_CODES.O)
    suspend operator fun invoke(emojiIndex: Int) {
        val now = System.currentTimeMillis()
        val todayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val mood = Mood(
            emojiIndex = emojiIndex,
            timestamp = now,
            date = todayStart
        )
        repository.insertMood(mood)
    }
}
