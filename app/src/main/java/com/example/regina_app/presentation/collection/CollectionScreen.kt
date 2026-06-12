package com.example.regina_app.presentation.collection

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.SelectableDates
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalUriHandler
import com.example.regina_app.ui.theme.DefaultSc
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.util.AnimatedCard
import com.example.regina_app.util.EmptyStateView
import com.example.regina_app.util.DainsleifMiniLoader
import com.example.regina_app.util.UiState
import com.example.regina_app.util.ShimmerSkeletonList
import com.example.regina_app.ui.components.LocalHazeState
import com.example.regina_app.ui.components.GlassCard
import com.example.regina_app.ui.components.glassSurface


import kotlinx.coroutines.launch
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState

data class Collage(val tag: String, val items: List<CollectionItem>)

// Кэшируем форматтер — не пересоздаём для каждого элемента списка
private val cachedCollectionFormatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy", java.util.Locale.US)
private val cachedZoneId = java.time.ZoneId.systemDefault()
private val cachedRussianDateRangeFormatter = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.forLanguageTag("ru-RU"))

private fun formatCollectionDate(timestamp: Long): String {
    val dateTime = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(timestamp), cachedZoneId)
    return dateTime.format(cachedCollectionFormatter)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    editItemId: Long? = null,
    onClearEditId: () -> Unit = {},
    onBackClick: () -> Unit = {},
    viewModel: CollectionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val selectedTags by viewModel.selectedTags.collectAsStateWithLifecycle()
    val selectedSortOptions by viewModel.selectedSortOptions.collectAsStateWithLifecycle()
    val selectedStartDate by viewModel.selectedStartDate.collectAsStateWithLifecycle()
    val selectedEndDate by viewModel.selectedEndDate.collectAsStateWithLifecycle()
    val snackHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<CollectionItem?>(null) }
    var itemToDelete by remember { mutableStateOf<CollectionItem?>(null) }
    var dismissStateToReset by remember { mutableStateOf<SwipeToDismissBoxState?>(null) }
    val swipeResetKeys = remember { androidx.compose.runtime.mutableStateMapOf<Long, Int>() }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedCollageTag by remember { mutableStateOf<String?>(null) }

    // Search and navigation variables
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var currentMatchIndex by remember { mutableIntStateOf(-1) }
    val lazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    val sortedItems = (uiState as? UiState.Success)?.data ?: emptyList()

    val selectedCollage = remember(sortedItems, selectedSortOptions, selectedCollageTag) {
        if (selectedCollageTag == null) null else {
            val filtered = sortedItems.filter { it.tag.lowercase(java.util.Locale.getDefault()).trim() == selectedCollageTag }
            if (filtered.isEmpty()) null else Collage(tag = selectedCollageTag!!, items = filtered)
        }
    }

    val searchResults = remember(sortedItems, searchQuery) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            sortedItems.mapIndexedNotNull { index, item ->
                val matchesContent = item.content.contains(searchQuery, ignoreCase = true)
                val matchesDescription = item.description.contains(searchQuery, ignoreCase = true)
                val matchesTag = item.tag.contains(searchQuery, ignoreCase = true)
                if (matchesContent || matchesDescription || matchesTag) index else null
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

    LaunchedEffect(editItemId) {
        if (editItemId != null) {
            val item = viewModel.selectFilterForItemId(editItemId)
            if (item != null) {
                editingItem = item
            }
            onClearEditId()
        }
    }

    val pullToRefreshState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        state = pullToRefreshState,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                        }
                    }
            ) {
                Header(
                    onBackClick = onBackClick,
                    selectedSortOptions = selectedSortOptions,
                    onSortOptionSelected = { viewModel.toggleSortOption(it) },
                    searchActive = searchActive,
                    onSearchActiveChange = { searchActive = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    searchResults = searchResults,
                    currentMatchIndex = currentMatchIndex,
                    onNavigateMatch = { goDown ->
                        if (searchResults.isNotEmpty()) {
                            currentMatchIndex = if (goDown) {
                                (currentMatchIndex + 1) % searchResults.size
                            } else {
                                (currentMatchIndex - 1 + searchResults.size) % searchResults.size
                            }
                            coroutineScope.launch {
                                lazyListState.animateScrollToItem(searchResults[currentMatchIndex])
                            }
                        }
                    },
                    onDatePickerClick = { showDatePicker = true }
                )
                FilterRow(
                    selectedTags = selectedTags,
                    selectedStartDate = selectedStartDate,
                    selectedEndDate = selectedEndDate,
                    onTagSelected = { viewModel.toggleTag(it) },
                    onClearDate = { viewModel.selectDateRange(null, null) }
                )
            }
            
            if (uiState is UiState.Loading) {
                val activeTag = selectedTags.firstOrNull() ?: "всё"
                val skeletonType = when (activeTag) {
                    "образы" -> "IMAGE"
                    "цитаты" -> "QUOTE"
                    "музыка" -> "MUSIC"
                    else -> "IMAGE"
                }
                ShimmerSkeletonList(itemType = skeletonType, count = 3)
            } else {
                when (val state = uiState) {
                    is UiState.Error -> {
                        LaunchedEffect(state.message) {
                            snackHostState.showSnackbar(state.message)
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
                                    icon = Icons.Outlined.Photo,
                                    message = "сохрани первый образ или цитату"
                                )
                            }
                        } else {
                            if (selectedTags.contains("коллажи")) {
                                val collages = remember(sortedItems, selectedSortOptions) {
                                    sortedItems
                                        .filter { it.tag.isNotBlank() }
                                        .groupBy { it.tag.lowercase(java.util.Locale.getDefault()).trim() }
                                        .map { (tag, items) -> Collage(tag = tag, items = items) }
                                        .let { list ->
                                            var compoundComparator: java.util.Comparator<Collage>? = null
                                            for (option in selectedSortOptions) {
                                                val comp: java.util.Comparator<Collage> = when (option) {
                                                    SortOption.DATE_DESC -> compareByDescending { collage ->
                                                        collage.items.maxOfOrNull { it.createdAt } ?: 0L
                                                    }
                                                    SortOption.DATE_ASC -> compareBy { collage ->
                                                        collage.items.minOfOrNull { it.createdAt } ?: 0L
                                                    }
                                                    SortOption.TAG_ASC -> compareBy { it.tag }
                                                    SortOption.SIZE_DESC -> compareByDescending { it.items.size }
                                                    SortOption.SIZE_ASC -> compareBy { it.items.size }
                                                }
                                                compoundComparator = compoundComparator?.then(comp) ?: comp
                                            }
                                            if (compoundComparator != null) {
                                                list.sortedWith(compoundComparator)
                                            } else {
                                                list
                                            }
                                        }
                                }

                                if (collages.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        EmptyStateView(
                                            icon = Icons.Outlined.Photo,
                                            message = "добавь теги к элементам,\nчтобы собрать коллаж по вайбу"
                                        )
                                    }
                                } else {
                                    CollageList(
                                        collages = collages,
                                        onCollageClick = { selectedCollageTag = it.tag }
                                    )
                                }
                            } else {
                                CollectionList(
                                    items = sortedItems,
                                    lazyListState = lazyListState,
                                    searchResults = searchResults,
                                    currentMatchIndex = currentMatchIndex,
                                    swipeResetKeys = swipeResetKeys,
                                    onItemClick = { editingItem = it },
                                    onSwipeToDeleteRequest = { item, state ->
                                        itemToDelete = item
                                        dismissStateToReset = state
                                    }
                                )
                            }
                        }
                    }
                    else -> {}
                }
            }
        }

        SnackbarHost(hostState = snackHostState, modifier = Modifier.align(Alignment.BottomCenter))

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add",
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        if (showAddDialog) {
            AddItemDialog(
                onDismiss = { showAddDialog = false },
                onSave = { type, content, tag, description ->
                    viewModel.addItem(type, content, tag, description)
                    showAddDialog = false
                }
            )
        }

        editingItem?.let { item ->
            EditItemDialog(
                item = item,
                onDismiss = { editingItem = null },
                onSave = { updatedItem ->
                    viewModel.updateItem(updatedItem)
                    editingItem = null
                },
                onDelete = {
                    viewModel.deleteItem(item.id)
                    editingItem = null
                }
            )
        }

        selectedCollage?.let { collage ->
            CollageDetailDialog(
                collage = collage,
                onDismiss = { selectedCollageTag = null },
                onItemClick = { item ->
                    editingItem = item
                }
            )
        }

        if (itemToDelete != null) {
            AlertDialog(
                onDismissRequest = {
                    val stateToReset = dismissStateToReset
                    val itemToReset = itemToDelete
                    coroutineScope.launch {
                        stateToReset?.snapTo(SwipeToDismissBoxValue.Settled)
                        itemToReset?.let { item ->
                            swipeResetKeys[item.id] = (swipeResetKeys[item.id] ?: 0) + 1
                        }
                    }
                    itemToDelete = null
                    dismissStateToReset = null
                },
                title = {
                    Text(
                        text = "Удалить элемент?",
                        fontFamily = DefaultSc,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    val message = when (itemToDelete?.type) {
                        ItemType.QUOTE -> "Вы действительно хотите удалить эту цитату из коллекции?"
                        ItemType.IMAGE -> "Вы действительно хотите удалить этот образ из коллекции?"
                        ItemType.MUSIC -> "Вы действительно хотите удалить эту аудиозапись из коллекции?"
                        null -> "Вы действительно хотите удалить этот элемент из коллекции?"
                    }
                    Text(
                        text = message,
                        fontFamily = DefaultSc
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            itemToDelete?.let { viewModel.deleteItem(it.id) }
                            itemToDelete = null
                            dismissStateToReset = null
                        },
                        shape = CircleShape
                    ) {
                        Text("Удалить", fontFamily = DefaultSc)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            val stateToReset = dismissStateToReset
                            val itemToReset = itemToDelete
                            coroutineScope.launch {
                                stateToReset?.snapTo(SwipeToDismissBoxValue.Settled)
                                itemToReset?.let { item ->
                                    swipeResetKeys[item.id] = (swipeResetKeys[item.id] ?: 0) + 1
                                }
                            }
                            itemToDelete = null
                            dismissStateToReset = null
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
fun CollectionList(
    items: List<CollectionItem>,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    searchResults: List<Int>,
    currentMatchIndex: Int,
    swipeResetKeys: Map<Long, Int> = emptyMap(),
    onItemClick: (CollectionItem) -> Unit = {},
    onSwipeToDeleteRequest: (CollectionItem, SwipeToDismissBoxState) -> Unit = { _, _ -> }
) {
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return if (available.x < 0f) {
                    Offset(available.x, 0f)
                } else {
                    Offset.Zero
                }
            }
        }
    }

    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
            val isHighlighted = searchResults.contains(index)
            val isActiveHighlight = isHighlighted && searchResults.indexOf(index) == currentMatchIndex

            AnimatedCard(index = index) {
                val resetKey = swipeResetKeys[item.id] ?: 0
                androidx.compose.runtime.key(item.id, resetKey) {
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = {
                            it == SwipeToDismissBoxValue.EndToStart
                        }
                    )

                    LaunchedEffect(dismissState.currentValue) {
                        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                            onSwipeToDeleteRequest(item, dismissState)
                        }
                    }

                    SwipeToDismissBox(
                        state = dismissState,
                        modifier = Modifier.nestedScroll(nestedScrollConnection),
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
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Удалить",
                                        tint = Color.White
                                    )
                                }
                            }
                        },
                        enableDismissFromStartToEnd = false
                    ) {
                        when (item.type) {
                            ItemType.QUOTE -> QuoteCard(
                                item = item,
                                isHighlighted = isHighlighted,
                                isActiveHighlight = isActiveHighlight,
                                onClick = { onItemClick(item) }
                            )
                            ItemType.IMAGE -> ImageTile(
                                item = item,
                                isHighlighted = isHighlighted,
                                isActiveHighlight = isActiveHighlight,
                                onClick = { onItemClick(item) }
                            )
                            ItemType.MUSIC -> MusicCard(
                                item = item,
                                isHighlighted = isHighlighted,
                                isActiveHighlight = isActiveHighlight,
                                onClick = { onItemClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Header(
    onBackClick: () -> Unit,
    selectedSortOptions: List<SortOption>,
    onSortOptionSelected: (SortOption) -> Unit,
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { 
                        Text(
                            "поиск в коллекции...", 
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
                    colors = androidx.compose.material3.TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )

                if (searchQuery.isNotBlank()) {
                    Text(
                        text = "${if (searchResults.isNotEmpty()) currentMatchIndex + 1 else 0}/${searchResults.size}",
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
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Предыдущее",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = { onNavigateMatch(true) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Следующее",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                IconButton(
                    onClick = {
                        onSearchActiveChange(false)
                        onSearchQueryChange("")
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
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
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "коллекция ✦",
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
                    imageVector = Icons.Default.Search,
                    contentDescription = "Поиск",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            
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
                        SortOption.entries.forEach { option ->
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
                                    } else {
                                        Spacer(modifier = Modifier.width(36.dp))
                                    }
                                },
                                onClick = {
                                    onSortOptionSelected(option)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterRow(
    selectedTags: List<String>,
    selectedStartDate: Long?,
    selectedEndDate: Long?,
    onTagSelected: (String) -> Unit,
    onClearDate: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val filters = listOf("всё", "коллажи", "образы", "цитаты", "музыка")
    val formatter = remember { java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy") }

    val filterRowNestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return Offset(available.x, 0f)
            }
        }
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .nestedScroll(filterRowNestedScrollConnection)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectedStartDate != null) {
            val startStr = java.time.Instant.ofEpochMilli(selectedStartDate)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .format(formatter)
            val dateStr = if (selectedEndDate != null && selectedEndDate != selectedStartDate) {
                val endStr = java.time.Instant.ofEpochMilli(selectedEndDate)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                    .format(formatter)
                "$startStr - $endStr"
            } else {
                startStr
            }
            
            item {
                Surface(
                    modifier = Modifier.clickable { onClearDate() },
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
                            imageVector = Icons.Default.Close,
                            contentDescription = "Сбросить дату",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        items(filters) { tag ->
            val isActive = selectedTags.contains(tag)
            val hazeState = LocalHazeState.current
            
            if (isActive) {
                Surface(
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onTagSelected(tag)
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = tag,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        fontSize = 14.sp
                    )
                }
            } else {
                com.example.regina_app.ui.components.GlassCard(
                    hazeState = hazeState,
                    cornerRadius = 49.dp,
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onTagSelected(tag)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tag,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuoteCard(
    item: CollectionItem,
    isHighlighted: Boolean = false,
    isActiveHighlight: Boolean = false,
    onClick: () -> Unit = {}
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val uriHandler = LocalUriHandler.current
    val extractedUrl = remember(item.content) { findUrl(item.content) }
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
    GlassCard(
        hazeState = hazeState,
        cornerRadius = 16.dp,
        borderBrush = borderBrush,
        borderWidth = borderWidth,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
            Text(
                text = item.content,
                color = MaterialTheme.colorScheme.secondary,
                fontFamily = DefaultSc,
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp
            )
            if (extractedUrl != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { openLinkSafe(uriHandler, extractedUrl) }
                        .padding(vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Открыть ссылку",
                        tint = primaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = extractedUrl,
                        color = primaryColor,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            Text(
                text = formatCollectionDate(item.createdAt),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun ImageTile(
    item: CollectionItem,
    isHighlighted: Boolean = false,
    isActiveHighlight: Boolean = false,
    onClick: () -> Unit = {}
) {
    // Определяем модель: если путь начинается с '/' — это локальный файл, иначе URI
    val imageModel: Any = remember(item.content) {
        if (item.content.startsWith("/")) {
            java.io.File(item.content)
        } else {
            item.content
        }
    }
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
    GlassCard(
        hazeState = hazeState,
        cornerRadius = 16.dp,
        borderBrush = borderBrush,
        borderWidth = borderWidth,
        modifier = Modifier.fillMaxWidth().height(200.dp).clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageModel,
                contentDescription = item.tag,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                error = rememberVectorPainter(Icons.Default.DarkMode)
            )

            val showOverlay = item.tag.isNotBlank() || item.description.isNotBlank()
            if (showOverlay) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.75f)
                                )
                            )
                        )
                        .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 12.dp)
                ) {
                    Column {
                        if (item.tag.isNotBlank()) {
                            Text(
                                text = "#${item.tag}",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = DefaultSc
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontFamily = DefaultSc,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicCard(
    item: CollectionItem,
    isHighlighted: Boolean = false,
    isActiveHighlight: Boolean = false,
    onClick: () -> Unit = {}
) {
    val accentColor = Color(0xFFBB86FC)
    val uriHandler = LocalUriHandler.current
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
    GlassCard(
        hazeState = hazeState,
        cornerRadius = 16.dp,
        borderBrush = borderBrush,
        borderWidth = borderWidth,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.description.ifBlank { "аудиозапись" },
                    color = MaterialTheme.colorScheme.secondary,
                    fontFamily = DefaultSc,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (item.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable {
                            try { uriHandler.openUri(item.content) } catch (_: Exception) {}
                        }
                ) {
                    Text(
                        text = item.content,
                        color = accentColor.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Открыть ссылку",
                        tint = accentColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = formatCollectionDate(item.createdAt),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemDialog(
    onDismiss: () -> Unit,
    onSave: (ItemType, String, String, String) -> Unit
) {
    var type by remember { mutableStateOf(ItemType.QUOTE) }
    var content by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
        if (uri != null) content = uri.toString()
    }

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
                    .padding(horizontal = 16.dp, vertical = 16.dp)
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
                text = "добавить в коллекцию",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 18.sp,
                fontFamily = DefaultSc,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Выбор типа
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val types = listOf(
                    Triple(ItemType.QUOTE, Icons.Default.FormatQuote, "цитата"),
                    Triple(ItemType.IMAGE, Icons.Default.Image, "образ"),
                    Triple(ItemType.MUSIC, Icons.Default.MusicNote, "музыка")
                )
                types.forEach { (itemType, icon, label) ->
                    val isActive = type == itemType
                    FilterChip(
                        selected = isActive,
                        onClick = {
                            type = itemType
                            // Авто-тег для музыки
                            if (itemType == ItemType.MUSIC && tag.isBlank()) tag = "музыка"
                            if (itemType == ItemType.QUOTE && tag == "музыка") tag = ""
                            if (itemType == ItemType.IMAGE && tag == "музыка") tag = ""
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                                softWrap = false
                            )
                        },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (type) {
                ItemType.QUOTE -> {
                    TextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("текст цитаты") },
                        modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                        minLines = 2,
                        colors = androidx.compose.material3.TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    val extractedUrl = remember(content) { findUrl(content) }
                    if (extractedUrl != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LinkPreviewRow(url = extractedUrl)
                    }
                }
                ItemType.IMAGE -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            onClick = { imagePicker.launch("image/*") },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (selectedImageUri == null) "выбрать изображение" else "изображение выбрано ✓",
                                    color = if (selectedImageUri == null) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        TextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("описание образа") },
                            placeholder = { Text("что значит для тебя...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                            modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                            minLines = 2,
                            colors = androidx.compose.material3.TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                    }
                }
                ItemType.MUSIC -> {
                    TextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("ссылка на аудио") },
                        placeholder = { Text("https://...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                        singleLine = true,
                        colors = androidx.compose.material3.TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("заметка о песне") },
                        placeholder = { Text("о чём она для тебя...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                        minLines = 2,
                        colors = androidx.compose.material3.TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            TextField(
                value = tag,
                onValueChange = { tag = it },
                label = { Text("тег") },
                modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                singleLine = true,
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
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
                    onClick = { onSave(type, content, tag, description) },
                    enabled = content.isNotBlank() || (type == ItemType.MUSIC && description.isNotBlank()),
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
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemDialog(
    item: CollectionItem,
    onDismiss: () -> Unit,
    onSave: (CollectionItem) -> Unit,
    onDelete: () -> Unit
) {
    var content by remember { mutableStateOf(item.content) }
    var tag by remember { mutableStateOf(item.tag) }
    var description by remember { mutableStateOf(item.description) }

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
                    .padding(horizontal = 24.dp, vertical = 16.dp)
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
            // Заголовок с иконкой типа
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                val (icon, label) = when (item.type) {
                    ItemType.QUOTE -> Icons.Default.FormatQuote to "редактировать цитату"
                    ItemType.IMAGE -> Icons.Default.Image to "редактировать образ"
                    ItemType.MUSIC -> Icons.Default.MusicNote to "редактировать аудио"
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 18.sp,
                    fontFamily = DefaultSc
                )
            }

            // Поля для разных типов
            when (item.type) {
                ItemType.QUOTE -> {
                    TextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("текст цитаты") },
                        modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                        minLines = 3,
                        colors = androidx.compose.material3.TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    val extractedUrl = remember(content) { findUrl(content) }
                    if (extractedUrl != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LinkPreviewRow(url = extractedUrl)
                    }
                }
                ItemType.IMAGE -> {
                    // Состояние пагера: страница 0 — изображение, страница 1 — поля редактирования
                    val editPagerState = rememberPagerState(pageCount = { 2 })
                    val editPagerScope = androidx.compose.runtime.rememberCoroutineScope()

                    // Индикаторные точки + подсказка
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(2) { index ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 5.dp)
                                    .size(if (editPagerState.currentPage == index) 9.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (editPagerState.currentPage == index)
                                            MaterialTheme.colorScheme.primary
                                        else
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                                    )
                                    .clickable {
                                        editPagerScope.launch {
                                            editPagerState.animateScrollToPage(index)
                                        }
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (editPagerState.currentPage == 0) "свайп → редактировать" else "← изображение",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontFamily = DefaultSc
                        )
                    }

                    // Пагер с двумя страницами
                    HorizontalPager(
                        state = editPagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalAlignment = Alignment.Top
                    ) { page ->
                        when (page) {
                            // Страница 0: просмотр изображения
                            0 -> {
                                val editImageModel: Any = remember(item.content) {
                                    if (item.content.startsWith("/")) java.io.File(item.content) else item.content
                                }
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight()
                                ) {
                                    AsyncImage(
                                        model = editImageModel,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(),
                                        contentScale = ContentScale.Fit,
                                        error = rememberVectorPainter(Icons.Default.DarkMode)
                                    )
                                }
                            }
                            // Страница 1: поля редактирования
                            1 -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight()
                                        .padding(horizontal = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TextField(
                                        value = description,
                                        onValueChange = { description = it },
                                        label = { Text("описание образа") },
                                        placeholder = { Text("что значит для тебя...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                                        modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                                        minLines = 3,
                                        colors = androidx.compose.material3.TextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            disabledContainerColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent
                                        )
                                    )
                                    val extractedUrl = remember(description) { findUrl(description) }
                                    val contentUrl = remember(content) { findUrl(content) }
                                    val urlToShow = extractedUrl ?: contentUrl
                                    if (urlToShow != null) {
                                        LinkPreviewRow(url = urlToShow)
                                    }
                                }
                            }
                        }
                    }
                }
                ItemType.MUSIC -> {
                    val uriHandler = LocalUriHandler.current
                    TextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("ссылка на аудио") },
                        placeholder = { Text("https://...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                        singleLine = true,
                        colors = androidx.compose.material3.TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    if (content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .clickable {
                                    try { uriHandler.openUri(content) } catch (_: Exception) {}
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "открыть ссылку",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.sp,
                                textDecoration = TextDecoration.Underline
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("заметка о песне") },
                        placeholder = { Text("о чём она для тебя...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                        minLines = 2,
                        colors = androidx.compose.material3.TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            TextField(
                value = tag,
                onValueChange = { tag = it },
                label = { Text("тег") },
                modifier = Modifier.fillMaxWidth().glassSurface(cornerRadius = 12.dp),
                singleLine = true,
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            // Дата создания
            Text(
                text = "создано: ${formatCollectionDate(item.createdAt)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Кнопки действий
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Кнопка удаления
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "удалить",
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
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
                        onClick = {
                            onSave(
                                item.copy(
                                    content = content,
                                    tag = tag,
                                    description = description
                                )
                            )
                        },
                        enabled = content.isNotBlank() || description.isNotBlank(),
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
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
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

@Composable
fun LinkPreviewRow(url: String) {
    val uriHandler = LocalUriHandler.current
    val primaryColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .clickable { openLinkSafe(uriHandler, url) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = primaryColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "открыть ссылку",
            color = primaryColor,
            fontSize = 13.sp,
            textDecoration = TextDecoration.Underline,
            fontFamily = DefaultSc
        )
    }
}

@Composable
fun CollageMosaicPreview(
    items: List<CollectionItem>,
    modifier: Modifier = Modifier
) {
    val images = remember(items) { items.filter { it.type == ItemType.IMAGE } }
    val quotes = remember(items) { items.filter { it.type == ItemType.QUOTE } }
    val music = remember(items) { items.filter { it.type == ItemType.MUSIC } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        if (images.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxSize()) {
                when (images.size) {
                    1 -> {
                        SingleImageTile(item = images[0], modifier = Modifier.fillMaxSize())
                    }
                    2 -> {
                        SingleImageTile(item = images[0], modifier = Modifier.weight(1f).fillMaxHeight())
                        Spacer(modifier = Modifier.width(2.dp))
                        SingleImageTile(item = images[1], modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    else -> {
                        SingleImageTile(item = images[0], modifier = Modifier.weight(2f).fillMaxHeight())
                        Spacer(modifier = Modifier.width(2.dp))
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            SingleImageTile(item = images[1], modifier = Modifier.weight(1f).fillMaxWidth())
                            Spacer(modifier = Modifier.height(2.dp))
                            SingleImageTile(item = images[2], modifier = Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (quotes.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FormatQuote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = quotes.size.toString(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = DefaultSc
                                )
                            }
                        }
                        if (music.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color(0xFFBB86FC),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = music.size.toString(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = DefaultSc
                                )
                            }
                        }
                    }
                    Text(
                        text = "эстетика без образов",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontFamily = DefaultSc
                    )
                }
            }
        }
    }
}

@Composable
fun SingleImageTile(
    item: CollectionItem,
    modifier: Modifier = Modifier
) {
    val imageModel: Any = remember(item.content) {
        if (item.content.startsWith("/")) {
            java.io.File(item.content)
        } else {
            item.content
        }
    }
    AsyncImage(
        model = imageModel,
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        error = rememberVectorPainter(Icons.Default.DarkMode)
    )
}

@Composable
fun CollageCard(
    collage: Collage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quotesCount = remember(collage.items) { collage.items.count { it.type == ItemType.QUOTE } }
    val imagesCount = remember(collage.items) { collage.items.count { it.type == ItemType.IMAGE } }
    val musicCount = remember(collage.items) { collage.items.count { it.type == ItemType.MUSIC } }

    val hazeState = LocalHazeState.current
    GlassCard(
        hazeState = hazeState,
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            CollageMosaicPreview(items = collage.items)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = collage.tag,
                        fontFamily = DefaultSc,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val itemDescription = remember(collage.items) {
                        val parts = mutableListOf<String>()
                        if (imagesCount > 0) parts.add("$imagesCount ${getRussianPlural(imagesCount, "образ", "образа", "образов")}")
                        if (quotesCount > 0) parts.add("$quotesCount ${getRussianPlural(quotesCount, "цитата", "цитаты", "цитат")}")
                        if (musicCount > 0) parts.add("$musicCount ${getRussianPlural(musicCount, "трек", "трека", "треков")}")
                        parts.joinToString(", ")
                    }
                    Text(
                        text = itemDescription,
                        fontFamily = DefaultSc,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = collage.items.size.toString(),
                        fontFamily = DefaultSc,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

private fun getRussianPlural(count: Int, one: String, few: String, many: String): String {
    val rem10 = count % 10
    val rem100 = count % 100
    return when (rem10) {
        1 -> if (rem100 != 11) one else many
        in 2..4 -> if (rem100 !in 10..19) few else many
        else -> many
    }
}

@Composable
fun CollageList(
    collages: List<Collage>,
    onCollageClick: (Collage) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        itemsIndexed(collages, key = { _, collage -> collage.tag }) { index, collage ->
            AnimatedCard(index = index) {
                CollageCard(
                    collage = collage,
                    onClick = { onCollageClick(collage) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollageDetailDialog(
    collage: Collage,
    onDismiss: () -> Unit,
    onItemClick: (CollectionItem) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "коллаж",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontFamily = DefaultSc
                        )
                        Text(
                            text = collage.tag,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = DefaultSc,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(collage.items, key = { _, item -> item.id }) { index, item ->
                        AnimatedCard(index = index) {
                            when (item.type) {
                                ItemType.QUOTE -> QuoteCard(
                                    item = item,
                                    onClick = { onItemClick(item) }
                                )
                                ItemType.IMAGE -> ImageTile(
                                    item = item,
                                    onClick = { onItemClick(item) }
                                )
                                ItemType.MUSIC -> MusicCard(
                                    item = item,
                                    onClick = { onItemClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

