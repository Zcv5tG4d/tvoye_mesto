package com.example.regina_app.presentation.home

import android.content.Context
import android.os.Build
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import com.example.regina_app.domain.model.MoodPoint
import com.example.regina_app.presentation.components.EmojiMarkerView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import java.time.format.TextStyle
import java.util.Locale



@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MoodChart(
    points: List<MoodPoint>,
    onPointSelected: (MoodPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "настроение за неделю",
            color = androidx.compose.ui.graphics.Color(0xFF9E8FFF).copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
            factory = { context ->
                LineChart(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    
                    isFocusable = false
                    isFocusableInTouchMode = false
                    
                    description.isEnabled = false
                    legend.isEnabled = false
                    setDrawGridBackground(false)
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    setTouchEnabled(true)
                    isDragEnabled = false
                    isScaleXEnabled = false
                    isScaleYEnabled = false
                    setPinchZoom(false)
                    
                    xAxis.apply {
                        position = XAxis.XAxisPosition.BOTTOM
                        setDrawGridLines(false)
                        setDrawAxisLine(false)
                        textColor = ("#99FFFFFF").toColorInt()
                        textSize = 9f
                    }
                    
                    axisLeft.apply {
                        isEnabled = false
                    }
                    
                    axisRight.apply {
                        isEnabled = false
                    }
                    
                    marker = EmojiMarkerView(context)
                }
            },
            update = { chart ->
                if (points.isEmpty()) return@AndroidView
                
                val entries = points.mapIndexed { index, point ->
                    Entry(index.toFloat(), point.value)
                }

                val lineDataSet = LineDataSet(entries, "Mood").apply {
                    color = ("#BF5FFF").toColorInt()
                    lineWidth = 1.5f
                    setDrawCircles(true)
                    setDrawCircleHole(false)
                    circleRadius = 2.5f
                    setCircleColor(("#00E5FF").toColorInt())
                    setDrawValues(false)
                    mode = LineDataSet.Mode.CUBIC_BEZIER
                }

                chart.data = LineData(lineDataSet)
                
                chart.xAxis.valueFormatter = IndexAxisValueFormatter(
                    points.map { point ->
                        point.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru"))
                    }
                )
                chart.xAxis.labelCount = points.size
                
                chart.setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry?, h: Highlight?) {
                        e?.let {
                            val idx = it.x.toInt().coerceIn(0, points.lastIndex)
                            onPointSelected(points[idx])
                        }
                    }
                    override fun onNothingSelected() {}
                })

                chart.invalidate()
            }
        )
    }
}
