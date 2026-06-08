package com.example.regina_app.domain.usecase

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.regina_app.domain.model.EmojiScale
import com.example.regina_app.domain.model.MoodPoint
import com.example.regina_app.domain.repository.MoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

class GetWeeklyMoodUseCase @Inject constructor(
    private val repository: MoodRepository
) {
    @RequiresApi(Build.VERSION_CODES.O)
    operator fun invoke(): Flow<List<MoodPoint>> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val startOfWeek = today.minusDays(6)
        
        val from = startOfWeek.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()

        return repository.getDailyAverages(from, to).map { averages ->
            val averagesMap = averages.associateBy { it.date }
            val moodPoints = mutableListOf<MoodPoint>()
            
            for (i in 0..6) {
                val date = startOfWeek.plusDays(i.toLong())
                val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
                
                // Находим среднее значение за этот день за O(1)
                val avgResult = averagesMap[dayStart]
                
                if (avgResult != null) {
                    val averageValue = avgResult.avg
                    val closestIndex = averageValue.roundToInt().coerceIn(1, 10)
                    val emojiItem = EmojiScale.entries[closestIndex - 1]
                    
                    moodPoints.add(
                        MoodPoint(
                            date = date,
                            mood = emojiItem.emoji,
                            value = averageValue
                        )
                    )
                } else {
                    // Если данных нет, по умолчанию 6f (спокойно)
                    val emojiItem = EmojiScale.entries[5] // index 6
                    moodPoints.add(
                        MoodPoint(
                            date = date,
                            mood = emojiItem.emoji,
                            value = 6f
                        )
                    )
                }
            }
            moodPoints
        }
    }
}
