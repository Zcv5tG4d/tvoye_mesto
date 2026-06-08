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

class GetMonthlyMoodChartUseCase @Inject constructor(
    private val moodRepository: MoodRepository
) {
    @RequiresApi(Build.VERSION_CODES.O)
    operator fun invoke(): Flow<List<MoodPoint>> {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.now()
        val fromDate = now.minusDays(29)
        
        val from = fromDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = now.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
            
        return moodRepository.getDailyAverages(from, to).map { averages ->
            val averagesMap = averages.associateBy { it.date }
            val moodPoints = mutableListOf<MoodPoint>()
            
            for (i in 0..29) {
                val date = fromDate.plusDays(i.toLong())
                val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
                
                val avgResult = averagesMap[dayStart]
                if (avgResult != null) {
                    val averageValue = avgResult.avg.coerceIn(1f, 10f)
                    val closestIndex = averageValue.roundToInt().coerceIn(1, 10)
                    val emojiItem = EmojiScale.entries[closestIndex - 1]
                    
                    moodPoints.add(
                        MoodPoint(
                            date = date,
                            mood = emojiItem.emoji,
                            value = averageValue
                        )
                    )
                }
            }
            moodPoints
        }
    }
}
