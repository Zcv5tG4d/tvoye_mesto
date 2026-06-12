package com.example.regina_app.presentation.moodchart

import android.os.Build
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.toColorInt
import androidx.compose.ui.graphics.toArgb
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.regina_app.domain.model.EmojiScale
import com.example.regina_app.domain.model.MoodEntry
import com.example.regina_app.domain.model.MoodPoint
import com.example.regina_app.presentation.components.EmojiMarkerView
import com.example.regina_app.ui.components.GlassCard
import com.example.regina_app.ui.components.glassSurface
import com.example.regina_app.ui.components.LocalHazeState
import com.example.regina_app.ui.theme.MainScreenColors
import com.example.regina_app.ui.theme.DefaultSc
import com.example.regina_app.util.LoadingView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MoodChartScreen(
    viewModel: MoodChartViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var chartRendered by remember { mutableStateOf(false) }
    val hazeState = LocalHazeState.current

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.selectDate(java.time.LocalDate.now())
        kotlinx.coroutines.delay(350)
        chartRendered = true
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(Color.Transparent)
            ) {
                Text(
                    text = "статистика ✦",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 20.sp,
                    fontFamily = DefaultSc,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                )
                TabRow(
                    selectedTabIndex = uiState.tabType.ordinal,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.secondary,
                    indicator = {},
                    divider = {},
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .height(48.dp)
                        .glassSurface(cornerRadius = 24.dp)
                ) {
                    Tab(
                        selected = uiState.tabType == TabType.MONTH,
                        onClick = { viewModel.setTabType(TabType.MONTH) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .then(
                                if (uiState.tabType == TabType.MONTH) {
                                    Modifier.background(MainScreenColors.GlassFill)
                                } else {
                                    Modifier
                                }
                            ),
                        text = {
                            Text(
                                "Месяц",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (uiState.tabType == TabType.MONTH) MainScreenColors.TextPrimary else MainScreenColors.TextSecondary,
                                fontFamily = DefaultSc
                            )
                        }
                    )
                    Tab(
                        selected = uiState.tabType == TabType.DAY,
                        onClick = { viewModel.setTabType(TabType.DAY) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .then(
                                if (uiState.tabType == TabType.DAY) {
                                    Modifier.background(MainScreenColors.GlassFill)
                                } else {
                                    Modifier
                                }
                            ),
                        text = {
                            Text(
                                "День",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (uiState.tabType == TabType.DAY) MainScreenColors.TextPrimary else MainScreenColors.TextSecondary,
                                fontFamily = DefaultSc
                            )
                        }
                    )
                }
            }
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                if (uiState.isLoading) {
                    LoadingView()
                } else {
                    when (uiState.tabType) {
                        TabType.MONTH -> {
                            if (uiState.monthlyPoints.isEmpty()) {
                                GlassCard(
                                    hazeState = hazeState,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(300.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "\uD83D\uDCC5", // 📅
                                                fontSize = 48.sp,
                                                modifier = Modifier.padding(bottom = 16.dp)
                                            )
                                            Text(
                                                text = "Нет данных за последние 30 дней",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MainScreenColors.TextSecondary
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (chartRendered) {
                                    GlassCard(
                                        hazeState = hazeState,
                                        cornerRadius = 24.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        MoodMonthChart(
                                            points = uiState.monthlyPoints,
                                            onPointSelected = { viewModel.selectMonthlyPoint(it) }
                                        )
                                    }
                                } else {
                                    LoadingView()
                                }
                            }
                        }
                        TabType.DAY -> {
                            // Селектор даты
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = { viewModel.selectDate(uiState.selectedDate.minusDays(1)) }) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Предыдущий день",
                                        tint = MainScreenColors.TextPrimary
                                    )
                                }
                                
                                val dateString = remember(uiState.selectedDate) {
                                    uiState.selectedDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru")))
                                }
                                
                                var showDatePicker by remember { mutableStateOf(false) }
                                
                                TextButton(
                                    onClick = { showDatePicker = true },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MainScreenColors.TitlePurple)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = dateString,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = DefaultSc
                                    )
                                }
                                
                                val isToday = remember(uiState.selectedDate) {
                                    uiState.selectedDate.isEqual(LocalDate.now())
                                }
                                
                                IconButton(
                                    onClick = { viewModel.selectDate(uiState.selectedDate.plusDays(1)) },
                                    enabled = !isToday
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Следующий день",
                                        tint = if (isToday) MainScreenColors.TextSecondary.copy(alpha = 0.3f) else MainScreenColors.TextPrimary
                                    )
                                }
                                
                                if (showDatePicker) {
                                    val datePickerState = rememberDatePickerState(
                                        initialSelectedDateMillis = uiState.selectedDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli(),
                                        selectableDates = object : SelectableDates {
                                            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                                                val todayUtcMillis = java.time.LocalDate.now().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                                                return utcTimeMillis <= todayUtcMillis
                                            }
                                            override fun isSelectableYear(year: Int): Boolean {
                                                return year <= LocalDate.now().year
                                            }
                                        }
                                    )
                                    
                                    Dialog(
                                        onDismissRequest = { showDatePicker = false },
                                        properties = DialogProperties(usePlatformDefaultWidth = false)
                                    ) {
                                        val locale = java.util.Locale.forLanguageTag("ru-RU")
                                        val configuration = LocalConfiguration.current
                                        val newConfiguration = remember(configuration) {
                                            android.content.res.Configuration(configuration).apply {
                                                setLocale(locale)
                                            }
                                        }
                                        CompositionLocalProvider(
                                            LocalConfiguration provides newConfiguration
                                        ) {
                                            GlassCard(
                                                hazeState = hazeState,
                                                cornerRadius = 28.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    DatePicker(
                                                        state = datePickerState,
                                                        title = {
                                                            Text(
                                                                text = "Выберите дату",
                                                                fontFamily = DefaultSc,
                                                                fontSize = 12.sp,
                                                                color = MainScreenColors.TextSecondary,
                                                                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp)
                                                            )
                                                        },
                                                        showModeToggle = false
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = 8.dp, end = 8.dp, bottom = 4.dp),
                                                        horizontalArrangement = Arrangement.End,
                                                    ) {
                                                        TextButton(onClick = { showDatePicker = false }) {
                                                            Text("Отмена", fontFamily = DefaultSc)
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        TextButton(onClick = {
                                                            datePickerState.selectedDateMillis?.let { millis ->
                                                                val date = Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                                                                viewModel.selectDate(date)
                                                            }
                                                            showDatePicker = false
                                                        }) {
                                                            Text("ОК", fontFamily = DefaultSc)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (uiState.dailyEntries.isEmpty()) {
                                GlassCard(
                                    hazeState = hazeState,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(300.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "\uD83D\uDE36", // 😶
                                                fontSize = 48.sp,
                                                modifier = Modifier.padding(bottom = 16.dp)
                                            )
                                            Text(
                                                text = "Нет отметок за этот день",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MainScreenColors.TextSecondary
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (chartRendered) {
                                    GlassCard(
                                        hazeState = hazeState,
                                        cornerRadius = 24.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        MoodDayChart(
                                            entries = uiState.dailyEntries,
                                            onEntrySelected = { viewModel.selectDailyEntry(it) }
                                        )
                                    }
                                } else {
                                    LoadingView()
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(120.dp))
            }

            // Выплывающий снизу TooltipCard
            val showTooltip = uiState.selectedMonthlyPoint != null || uiState.selectedDailyEntry != null
            AnimatedVisibility(
                visible = showTooltip,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                GlassCard(
                    hazeState = hazeState,
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp)) {
                        IconButton(
                            onClick = { viewModel.clearSelections() },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Закрыть",
                                tint = MainScreenColors.TextPrimary
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(end = 40.dp)
                        ) {
                            if (uiState.selectedMonthlyPoint != null) {
                                val point = uiState.selectedMonthlyPoint!!
                                val dateStr = point.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru")))
                                val avgVal = point.value
                                val roundedIndex = avgVal.roundToInt().coerceIn(1, 10)
                                val emojiItem = EmojiScale.entries[roundedIndex - 1]
                                val parsedColor = try {
                                    Color(("#" + emojiItem.colorHex).toColorInt())
                                } catch (e: Exception) {
                                    MaterialTheme.colorScheme.primary
                                }

                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MainScreenColors.TextPrimary
                                )
                                
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = emojiItem.emoji,
                                        fontSize = 32.sp
                                    )
                                    Column {
                                        Text(
                                            text = emojiItem.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = parsedColor
                                        )
                                        Text(
                                            text = String.format(Locale.US, "Средняя оценка: %.1f / 10", avgVal),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MainScreenColors.TextSecondary
                                        )
                                    }
                                }
                            } else if (uiState.selectedDailyEntry != null) {
                                val entry = uiState.selectedDailyEntry!!
                                val timeStr = Instant.ofEpochMilli(entry.timestamp)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalTime()
                                    .format(DateTimeFormatter.ofPattern("HH:mm"))
                                val dateStr = entry.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru")))
                                val emojiItem = EmojiScale.entries.getOrNull(entry.emojiIndex - 1)
                                val parsedColor = try {
                                    Color(("#" + (emojiItem?.colorHex ?: "FF3B30")).toColorInt())
                                } catch (e: Exception) {
                                    MaterialTheme.colorScheme.primary
                                }

                                Text(
                                    text = "$dateStr в $timeStr",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MainScreenColors.TextPrimary
                                )
                                
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = entry.emoji,
                                        fontSize = 32.sp
                                    )
                                    Column {
                                        Text(
                                            text = entry.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = parsedColor
                                        )
                                        Text(
                                            text = "Оценка: ${entry.emojiIndex} / 10",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MainScreenColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MoodMonthChart(
    points: List<MoodPoint>,
    onPointSelected: (MoodPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(8.dp),
        factory = { context ->
            LineChart(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                description.isEnabled = false
                legend.isEnabled = false
                setDrawGridBackground(false)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setTouchEnabled(true)
                isDragEnabled = true
                isScaleXEnabled = true
                isScaleYEnabled = false
                setPinchZoom(false)

                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    setDrawAxisLine(true)
                    textSize = 10f
                }

                axisLeft.apply {
                    setDrawGridLines(true)
                    textSize = 10f
                    axisMinimum = 0.5f
                    axisMaximum = 10.5f
                    labelCount = 10
                    valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            val rounded = value.roundToInt()
                            return if (Math.abs(value - rounded) < 0.01f && rounded in 1..10) {
                                rounded.toString()
                            } else {
                                ""
                            }
                        }
                    }
                    setDrawAxisLine(false)
                }

                axisRight.apply {
                    isEnabled = false
                }

                setOnTouchListener { v, event ->
                    when (event.action) {
                        android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_MOVE -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }

                marker = EmojiMarkerView(context)
            }
        },
        update = { chart ->
            val axisColorArgb = Color.White.copy(alpha = 0.6f).toArgb()
            val gridColorArgb = Color.White.copy(alpha = 0.1f).toArgb()
            val axisLineColorArgb = Color.White.copy(alpha = 0.2f).toArgb()

            chart.xAxis.apply {
                axisLineColor = axisLineColorArgb
                textColor = axisColorArgb
            }
            chart.axisLeft.apply {
                gridColor = gridColorArgb
                textColor = axisColorArgb
            }

            if (points.isEmpty()) {
                chart.clear()
                return@AndroidView
            }

            val entries = points.mapIndexed { index, point ->
                Entry(index.toFloat(), point.value)
            }

            val lineDataSet = LineDataSet(entries, "MonthMood").apply {
                color = ("#BF5FFF").toColorInt()
                lineWidth = 2.5f
                setDrawCircles(true)
                setDrawCircleHole(false)
                circleRadius = 4f
                setCircleColor(("#00E5FF").toColorInt())
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                
                setDrawFilled(true)
                fillColor = ("#BF5FFF").toColorInt()
                fillAlpha = 30
            }

            chart.data = LineData(lineDataSet)

            chart.xAxis.valueFormatter = IndexAxisValueFormatter(
                points.map { point ->
                    point.date.format(DateTimeFormatter.ofPattern("dd.MM"))
                }
            )
            chart.xAxis.labelCount = if (points.size > 5) 5 else points.size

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

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MoodDayChart(
    entries: List<MoodEntry>,
    onEntrySelected: (MoodEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(8.dp),
        factory = { context ->
            LineChart(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                description.isEnabled = false
                legend.isEnabled = false
                setDrawGridBackground(false)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setTouchEnabled(true)
                isDragEnabled = true
                isScaleXEnabled = true
                isScaleYEnabled = false
                setPinchZoom(false)

                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    setDrawAxisLine(true)
                    textSize = 10f
                }

                axisLeft.apply {
                    setDrawGridLines(true)
                    textSize = 10f
                    axisMinimum = 0.5f
                    axisMaximum = 10.5f
                    labelCount = 10
                    valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            val rounded = value.roundToInt()
                            return if (Math.abs(value - rounded) < 0.01f && rounded in 1..10) {
                                rounded.toString()
                            } else {
                                ""
                            }
                        }
                    }
                    setDrawAxisLine(false)
                }

                axisRight.apply {
                    isEnabled = false
                }

                setOnTouchListener { v, event ->
                    when (event.action) {
                        android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_MOVE -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }

                marker = EmojiMarkerView(context)
            }
        },
        update = { chart ->
            val axisColorArgb = Color.White.copy(alpha = 0.6f).toArgb()
            val gridColorArgb = Color.White.copy(alpha = 0.1f).toArgb()
            val axisLineColorArgb = Color.White.copy(alpha = 0.2f).toArgb()

            chart.xAxis.apply {
                axisLineColor = axisLineColorArgb
                textColor = axisColorArgb
            }
            chart.axisLeft.apply {
                gridColor = gridColorArgb
                textColor = axisColorArgb
            }

            if (entries.isEmpty()) {
                chart.clear()
                return@AndroidView
            }

            val chartEntries = entries.mapIndexed { index, entry ->
                Entry(index.toFloat(), entry.emojiIndex.toFloat())
            }

            val lineDataSet = LineDataSet(chartEntries, "DayMood").apply {
                color = ("#00E5FF").toColorInt()
                lineWidth = 2.5f
                setDrawCircles(true)
                setDrawCircleHole(false)
                circleRadius = 4f
                setCircleColor(("#BF5FFF").toColorInt())
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                
                setDrawFilled(true)
                fillColor = ("#00E5FF").toColorInt()
                fillAlpha = 30
            }

            chart.data = LineData(lineDataSet)

            val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
            val timeLabels = entries.map { entry ->
                Instant.ofEpochMilli(entry.timestamp)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(timeFormatter)
            }

            chart.xAxis.valueFormatter = IndexAxisValueFormatter(timeLabels)
            chart.xAxis.labelCount = if (entries.size > 5) 5 else entries.size

            chart.setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                override fun onValueSelected(e: Entry?, h: Highlight?) {
                    e?.let {
                        val idx = it.x.toInt().coerceIn(0, entries.lastIndex)
                        onEntrySelected(entries[idx])
                    }
                }
                override fun onNothingSelected() {}
            })

            chart.invalidate()
        }
    )
}
