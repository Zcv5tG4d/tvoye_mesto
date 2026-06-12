package com.example.regina_app.presentation.thoughts

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.SelectableDates
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.regina_app.ui.theme.DefaultSc
import com.example.regina_app.ui.components.LocalHazeState
import com.example.regina_app.ui.components.GlassCard
import com.example.regina_app.ui.components.glassSurface
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.util.AnimatedCard
import com.example.regina_app.util.EmptyStateView
import com.example.regina_app.util.LoadingView
import com.example.regina_app.util.DainsleifMiniLoader
import com.example.regina_app.util.UiState
import com.example.regina_app.util.ShimmerSkeletonList
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

import androidx.navigation.NavController



// Кэшируем форматтеры и таймзону для оптимизации производительности
private val cachedRussianDateRangeFormatter = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.forLanguageTag("ru-RU"))

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThoughtsScreen(
    navController: NavController,
    viewModel: ThoughtsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val selectedStartDate by viewModel.selectedStartDate.collectAsStateWithLifecycle()
    val selectedEndDate by viewModel.selectedEndDate.collectAsStateWithLifecycle()
    val selectedSortOptions by viewModel.selectedSortOptions.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showBottomSheet by remember { mutableStateOf(false) }
    var editingThought by remember { mutableStateOf<Thought?>(null) }
    var thoughtToDelete by remember { mutableStateOf<Thought?>(null) }
    var thoughtDismissStateToReset by remember { mutableStateOf<SwipeToDismissBoxState?>(null) }
    val thoughtSwipeResetKeys = remember { androidx.compose.runtime.mutableStateMapOf<Long, Int>() }
    var showDatePicker by remember { mutableStateOf(false) }

    // Search and navigation variables
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var currentMatchIndex by remember { mutableStateOf(-1) }
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val thoughts = (uiState as? UiState.Success)?.data ?: emptyList()
    val searchResults = remember(thoughts, searchQuery) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            thoughts.mapIndexedNotNull { index, thought ->
                if (thought.text.contains(searchQuery, ignoreCase = true)) index else null
            }
        }
    }

    LaunchedEffect(searchResults) {
        if (searchResults.isEmpty()) {
            currentMatchIndex = -1
        } else {
            currentMatchIndex = 0
            // Небольшая задержка, чтобы дать время на появление клавиатуры и пересчет размеров списка
            kotlinx.coroutines.delay(100)
            lazyListState.scrollToItem(searchResults[0])
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showBottomSheet = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape
            ) {
                Icon(androidx.compose.material.icons.Icons.Rounded.Add, contentDescription = "Add thought")
            }
        },
        floatingActionButtonPosition = androidx.compose.material3.FabPosition.End
    ) { innerPadding ->
        val pullToRefreshState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            state = pullToRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            indicator = {
                val fraction = pullToRefreshState.distanceFraction
                if (isRefreshing || fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .graphicsLayer {
                                val targetAlpha = if (isRefreshing) 1f else fraction.coerceIn(0f, 1f)
                                val targetScale = if (isRefreshing) 1f else fraction.coerceIn(0.7f, 1f)
                                alpha = targetAlpha
                                scaleX = targetScale
                                scaleY = targetScale
                            }
                    ) {
                        DainsleifMiniLoader()
                    }
                }
            }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    ThoughtsHeader(
                        selectedSortOptions = selectedSortOptions,
                        onSortOptionToggle = { viewModel.toggleSortOption(it) },
                        searchActive = searchActive,
                        onSearchActiveChange = { searchActive = it },
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        searchResults = searchResults,
                        currentMatchIndex = currentMatchIndex,
                        onNavigateMatch = { goDown ->
                            if (searchResults.isNotEmpty()) {
                                if (goDown) {
                                    currentMatchIndex = (currentMatchIndex + 1) % searchResults.size
                                } else {
                                    currentMatchIndex = (currentMatchIndex - 1 + searchResults.size) % searchResults.size
                                }
                                coroutineScope.launch {
                                    lazyListState.animateScrollToItem(searchResults[currentMatchIndex])
                                }
                            }
                        },
                        onDatePickerClick = { showDatePicker = true }
                    )
                    
                    if (selectedStartDate != null) {
                        val formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")
                        val startStr = java.time.Instant.ofEpochMilli(selectedStartDate!!)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDate()
                            .format(formatter)
                        val dateStr = if (selectedEndDate != null && selectedEndDate != selectedStartDate) {
                            val endStr = java.time.Instant.ofEpochMilli(selectedEndDate!!)
                                .atZone(java.time.ZoneId.systemDefault())
                                .toLocalDate()
                                .format(formatter)
                            "$startStr - $endStr"
                        } else {
                            startStr
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.clickable { viewModel.selectDateRange(null, null) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "📅 $dateStr",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 14.sp,
                                        fontFamily = DefaultSc
                                    )
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Default.Close,
                                        contentDescription = "Сбросить дату",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                
                if (uiState is UiState.Loading) {
                    ShimmerSkeletonList(itemType = "THOUGHT", count = 3)
                } else {
                    when (val state = uiState) {
                        is UiState.Error -> {
                            LaunchedEffect(state.message) {
                                snackbarHostState.showSnackbar(state.message)
                            }
                        }
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmptyStateView(
                                        icon = androidx.compose.material.icons.Icons.Outlined.Lightbulb,
                                        message = "добавь свою первую мысль"
                                    )
                                }
                            } else {
                                ThoughtsList(
                                    thoughts = state.data,
                                    lazyListState = lazyListState,
                                    searchResults = searchResults,
                                    currentMatchIndex = currentMatchIndex,
                                    thoughtSwipeResetKeys = thoughtSwipeResetKeys,
                                    onSwipeToDeleteRequest = { thought, swipeState ->
                                        thoughtToDelete = thought
                                        thoughtDismissStateToReset = swipeState
                                    },
                                    onAskDainsleif = { thought ->
                                        val mood = viewModel.todayMood.value ?: ""
                                        val encodedText = android.net.Uri.encode(thought.text)
                                        val encodedMood = android.net.Uri.encode(mood)
                                        navController.navigate("dainsleif_chat?context=$encodedText&mood=$encodedMood")
                                    },
                                    onThoughtClick = { thought ->
                                        editingThought = thought
                                    }
                                )
                            }
                        }
                        is UiState.Loading -> { /* Handled by outer if */ }
                    }
                }
            }




        }

        if (showBottomSheet) {
            val haptic = LocalHapticFeedback.current
            AddThoughtBottomSheet(
                onDismiss = { showBottomSheet = false },
                onSave = { text ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.addThought(text)
                    showBottomSheet = false
                }
            )
        }

        editingThought?.let { thought ->
            val haptic = LocalHapticFeedback.current
            EditThoughtBottomSheet(
                thought = thought,
                onDismiss = { editingThought = null },
                onSave = { updatedText ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.updateThought(thought.copy(text = updatedText))
                    editingThought = null
                },
                onDelete = {
                    viewModel.deleteThought(thought.id)
                    editingThought = null
                }
            )
        }

        if (thoughtToDelete != null) {
            AlertDialog(
                onDismissRequest = {
                    val stateToReset = thoughtDismissStateToReset
                    val itemToReset = thoughtToDelete
                    coroutineScope.launch {
                        stateToReset?.snapTo(SwipeToDismissBoxValue.Settled)
                        itemToReset?.let { thought ->
                            thoughtSwipeResetKeys[thought.id] = (thoughtSwipeResetKeys[thought.id] ?: 0) + 1
                        }
                    }
                    thoughtToDelete = null
                    thoughtDismissStateToReset = null
                },
                title = {
                    Text(
                        text = "Удалить мысль?",
                        fontFamily = DefaultSc,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Вы действительно хотите удалить эту мысль?",
                        fontFamily = DefaultSc
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            thoughtToDelete?.let { viewModel.deleteThought(it.id) }
                            thoughtToDelete = null
                            thoughtDismissStateToReset = null
                        },
                        shape = CircleShape
                    ) {
                        Text("Удалить", fontFamily = DefaultSc)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            val stateToReset = thoughtDismissStateToReset
                            val itemToReset = thoughtToDelete
                            coroutineScope.launch {
                                stateToReset?.snapTo(SwipeToDismissBoxValue.Settled)
                                itemToReset?.let { thought ->
                                    thoughtSwipeResetKeys[thought.id] = (thoughtSwipeResetKeys[thought.id] ?: 0) + 1
                                }
                            }
                            thoughtToDelete = null
                            thoughtDismissStateToReset = null
                        }
                    ) {
                        Text("Отмена", fontFamily = DefaultSc)
                    }
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surface
            )
        }

        if (showDatePicker) {
            val dateRangePickerState = rememberDateRangePickerState(
                initialSelectedStartDateMillis = selectedStartDate,
                initialSelectedEndDateMillis = selectedEndDate,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val todayUtcMillis = java.time.LocalDate.now().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                        return utcTimeMillis <= todayUtcMillis
                    }
                    override fun isSelectableYear(year: Int): Boolean {
                        return year <= java.time.LocalDate.now().year
                    }
                }
            )
            Dialog(
                onDismissRequest = { showDatePicker = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                val locale = java.util.Locale.forLanguageTag("ru-RU")
                val configuration = androidx.compose.ui.platform.LocalConfiguration.current
                val newConfiguration = remember(configuration) {
                    android.content.res.Configuration(configuration).apply {
                        setLocale(locale)
                    }
                }
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalConfiguration provides newConfiguration
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(540.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                DateRangePicker(
                                    state = dateRangePickerState,
                                    modifier = Modifier.fillMaxSize(),
                                    title = {
                                        Text(
                                            text = "Выбор периода",
                                            fontFamily = DefaultSc,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp)
                                        )
                                    },
                                    headline = {
                                        val startText = dateRangePickerState.selectedStartDateMillis?.let {
                                            java.time.Instant.ofEpochMilli(it)
                                                .atZone(java.time.ZoneOffset.UTC)
                                                .toLocalDate()
                                                .format(cachedRussianDateRangeFormatter)
                                        } ?: "Начало"
                                        val endText = dateRangePickerState.selectedEndDateMillis?.let {
                                            java.time.Instant.ofEpochMilli(it)
                                                .atZone(java.time.ZoneOffset.UTC)
                                                .toLocalDate()
                                                .format(cachedRussianDateRangeFormatter)
                                        } ?: "Конец"
                                        
                                        Row(
                                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$startText — $endText",
                                                fontFamily = DefaultSc,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    },
                                    showModeToggle = false
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, end = 8.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { showDatePicker = false }) {
                                    Text("Отмена", fontFamily = DefaultSc)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(onClick = {
                                    viewModel.selectDateRange(
                                        dateRangePickerState.selectedStartDateMillis,
                                        dateRangePickerState.selectedEndDateMillis
                                    )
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThoughtsList(
    thoughts: List<Thought>,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    searchResults: List<Int>,
    currentMatchIndex: Int,
    thoughtSwipeResetKeys: Map<Long, Int> = emptyMap(),
    onSwipeToDeleteRequest: (Thought, SwipeToDismissBoxState) -> Unit,
    onAskDainsleif: (Thought) -> Unit,
    onThoughtClick: (Thought) -> Unit
) {
    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(
            items = thoughts,
            key = { _, thought -> thought.id }
        ) { index, thought ->
            AnimatedCard(index = index) {
                val resetKey = thoughtSwipeResetKeys[thought.id] ?: 0
                androidx.compose.runtime.key(thought.id, resetKey) {
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = {
                            it == SwipeToDismissBoxValue.EndToStart
                        }
                    )

                    LaunchedEffect(dismissState.currentValue) {
                        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                            onSwipeToDeleteRequest(thought, dismissState)
                        }
                    }

                    val isHighlighted = searchResults.contains(index)
                    val isActiveHighlight = isHighlighted && searchResults.indexOf(index) == currentMatchIndex

                    SwipeToDismissBox(
                        state = dismissState,
                        modifier = Modifier,
                        backgroundContent = {
                            val color = when (dismissState.dismissDirection) {
                                SwipeToDismissBoxValue.EndToStart -> Color.Red.copy(alpha = 0.8f)
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(color, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                                    Icon(
                                        androidx.compose.material.icons.Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = Color.White
                                    )
                                }
                            }
                        },
                        enableDismissFromStartToEnd = false
                    ) {
                        NoteCard(
                            thought = thought,
                            isHighlighted = isHighlighted,
                            isActiveHighlight = isActiveHighlight,
                            onAskDainsleif = { onAskDainsleif(thought) },
                            onClick = { onThoughtClick(thought) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThoughtsHeader(
    selectedSortOptions: List<ThoughtSortOption>,
    onSortOptionToggle: (ThoughtSortOption) -> Unit,
    searchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<Int>,
    currentMatchIndex: Int,
    onNavigateMatch: (Boolean) -> Unit,
    onDatePickerClick: () -> Unit
) {
    var showSortMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (searchActive) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { 
                        Text(
                            "поиск мыслей...", 
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontFamily = DefaultSc
                        ) 
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 14.sp,
                        fontFamily = DefaultSc,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )

                if (searchQuery.isNotBlank() && searchResults.isNotEmpty()) {
                    Text(
                        text = "${currentMatchIndex + 1}/${searchResults.size}",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 12.sp,
                        fontFamily = DefaultSc,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { onNavigateMatch(false) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.KeyboardArrowUp,
                            contentDescription = "Предыдущее",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = { onNavigateMatch(true) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.KeyboardArrowDown,
                            contentDescription = "Следующее",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else if (searchQuery.isNotBlank()) {
                    Text(
                        text = "0/0",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontFamily = DefaultSc,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onSearchActiveChange(false)
                        onSearchQueryChange("")
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Close,
                        contentDescription = "Закрыть поиск",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Outlined.Create,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "мысли ✦",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 20.sp,
                    fontFamily = DefaultSc
                )
            }
            IconButton(
                onClick = { onSearchActiveChange(true) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Search,
                    contentDescription = "Поиск",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onDatePickerClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Выбрать дату",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box {
                IconButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Сортировка",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                MaterialTheme(
                    shapes = MaterialTheme.shapes.copy(
                        extraSmall = RoundedCornerShape(24.dp)
                    )
                ) {
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
                                RoundedCornerShape(24.dp)
                            )
                    ) {
                        ThoughtSortOption.entries.forEach { option ->
                            val index = selectedSortOptions.indexOf(option)
                            val isSelected = index != -1
                            DropdownMenuItem(
                                text = { 
                                    Text(
                                        text = option.title,
                                        fontFamily = DefaultSc,
                                        fontSize = 14.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    if (isSelected) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = (index + 1).toString(),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = DefaultSc
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    onSortOptionToggle(option)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun NoteCard(
    thought: Thought,
    isHighlighted: Boolean = false,
    isActiveHighlight: Boolean = false,
    onAskDainsleif: () -> Unit,
    onClick: () -> Unit
) {
    val hazeState = LocalHazeState.current
    val borderBrush = when {
        isActiveHighlight -> androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)
        isHighlighted -> androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        else -> null
    }
    val borderWidth = when {
        isActiveHighlight -> 2.dp
        isHighlighted -> 1.dp
        else -> 1.5.dp
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    GlassCard(
        hazeState = hazeState,
        cornerRadius = 16.dp,
        borderBrush = borderBrush,
        borderWidth = borderWidth,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatDate(thought.createdAt),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = thought.text,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp
                )
                val extractedUrl = remember(thought.text) { findUrl(thought.text) }
                if (extractedUrl != null) {
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { openLinkSafe(uriHandler, extractedUrl) }
                            .padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Открыть ссылку",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = extractedUrl,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onAskDainsleif,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFF007F), // Маджента / Звездный розовый
                                Color(0xFF7B1FA2), // Фиолетовый
                                Color(0xFF00E5FF)  // Сияющий бирюзовый
                            )
                        )
                    )
                    .border(BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.8f)), CircleShape)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Rounded.AutoAwesome,
                    contentDescription = "Спросить Дайнслейфа",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun DainsleifDialog(
    responseState: UiState<String>?,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .clickable(enabled = false, onClick = {}) // Предотвращаем закрытие при тапе по телу окна
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Дайнслейф",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DefaultSc
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            androidx.compose.material.icons.Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                when (responseState) {
                    is UiState.Loading -> {
                        DainsleifMiniLoader()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Хранитель ветвей прислушивается...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic
                        )
                    }
                    is UiState.Error -> {
                        Text(
                            text = "Дайнслейф сейчас безмолвствует... Попробуйте обратиться к нему позже.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    is UiState.Success -> {
                        Text(
                            text = "« ${responseState.data} »",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontStyle = FontStyle.Italic,
                            fontFamily = DefaultSc,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                    }
                    else -> {}
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddThoughtBottomSheet(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        val hazeState = LocalHazeState.current
        GlassCard(
            hazeState = hazeState,
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .imePadding()
                    .padding(bottom = 32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                )
                Spacer(modifier = Modifier.height(16.dp))
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                placeholder = { Text("что у тебя на уме?") },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
            val extractedUrl = remember(text) { findUrl(text) }
            if (extractedUrl != null) {
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clickable { openLinkSafe(uriHandler, extractedUrl) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "открыть ссылку",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        fontFamily = DefaultSc
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onSave(text) },
                modifier = Modifier.align(Alignment.End),
                enabled = text.isNotBlank(),
                shape = CircleShape
            ) {
                Text("Сохранить")
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditThoughtBottomSheet(
    thought: Thought,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit
) {
    var text by remember { mutableStateOf(thought.text) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        val hazeState = LocalHazeState.current
        GlassCard(
            hazeState = hazeState,
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .imePadding()
                    .padding(bottom = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                )
                Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "редактировать мысль",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 18.sp,
                fontFamily = DefaultSc,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                placeholder = { Text("что у тебя на уме?") },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
            val extractedUrl = remember(text) { findUrl(text) }
            if (extractedUrl != null) {
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clickable { openLinkSafe(uriHandler, extractedUrl) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "открыть ссылку",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        fontFamily = DefaultSc
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "создано: ${formatDate(thought.createdAt)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.TextButton(
                    onClick = onDelete,
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Удалить",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "удалить",
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "отмена",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = { onSave(text) },
                        enabled = text.isNotBlank() && text != thought.text,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "сохранить",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
}

// Кэшируем форматтеры — не пересоздаём для каждого элемента списка
private val cachedTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val cachedFullFormatter = DateTimeFormatter.ofPattern("dd MMMM, HH:mm", Locale.forLanguageTag("ru"))
private val cachedZoneId = ZoneId.systemDefault()

@RequiresApi(Build.VERSION_CODES.O)
fun formatDate(timestamp: Long): String {
    val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), cachedZoneId)
    val date = dateTime.toLocalDate()
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)

    val timeStr = dateTime.format(cachedTimeFormatter)

    return when (date) {
        today -> "сегодня, $timeStr"
        yesterday -> "вчера, $timeStr"
        else -> dateTime.format(cachedFullFormatter)
    }
}

private fun findUrl(text: String): String? {
    val regex = """https?://[^\s,;!?()\[\]'"]+""".toRegex()
    return regex.find(text)?.value
}

private fun openLinkSafe(uriHandler: androidx.compose.ui.platform.UriHandler, url: String) {
    try {
        val formattedUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) {
            "https://$url"
        } else {
            url
        }
        uriHandler.openUri(formattedUrl)
    } catch (_: Exception) {}
}
