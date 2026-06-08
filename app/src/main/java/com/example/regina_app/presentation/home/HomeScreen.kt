package com.example.regina_app.presentation.home

import android.os.Build
import com.example.regina_app.domain.model.MoodPoint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.regina_app.ui.theme.DefaultSc
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.util.LoadingView
import com.example.regina_app.util.DainsleifMiniLoader
import com.example.regina_app.util.UiState
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material.icons.rounded.Edit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import com.example.regina_app.presentation.components.EmojiWheelPicker
import com.example.regina_app.domain.model.EmojiScale
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.annotation.RequiresApi

import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.HomeScreen(
    navController: NavController,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onNavigateToCollection: (editId: Long?) -> Unit = {},
    onNavigateToPage: (index: Int) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedImageItem by remember { mutableStateOf<CollectionItem?>(null) }

    val pullToRefreshState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        state = pullToRefreshState,
        modifier = Modifier.fillMaxSize(),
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
        if (uiState is UiState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                LoadingView()
            }
        } else {
            when (val state = uiState) {
                is UiState.Success -> {
                    var currentSelectedIndex by remember { mutableStateOf(state.data.selectedMoodIndex ?: 8) }
                    LaunchedEffect(state.data.selectedMoodIndex) {
                        state.data.selectedMoodIndex?.let {
                            currentSelectedIndex = it
                        }
                    }

                    HomeContent(
                        animatedVisibilityScope = animatedVisibilityScope,
                        state = state.data,
                        selectedEmojiIndex = currentSelectedIndex,
                        onEmojiSelect = { currentSelectedIndex = it },
                        onMoodSave = {
                            viewModel.onMoodSelected(currentSelectedIndex)
                            scope.launch {
                                snackbarHostState.showSnackbar("Настроение отмечено!")
                            }
                        },
                        onMoodDelete = {
                            viewModel.deleteTodayMood()
                            scope.launch {
                                snackbarHostState.showSnackbar("Отметка удалена!")
                            }
                        },
                        onAskDainsleif = { x, y ->
                            val lastItemText = when (val item = state.data.lastItem) {
                                is Thought -> item.text
                                is CollectionItem -> {
                                    when (item.type) {
                                        ItemType.IMAGE -> {
                                            val tagText = if (item.tag.isNotBlank()) " с тегом: #${item.tag}" else ""
                                            val descText = if (item.description.isNotBlank()) " и описанием: \"${item.description}\"" else ""
                                            "Добавлен новый образ$tagText$descText"
                                        }
                                        ItemType.QUOTE -> "Добавлена новая цитата: \"${item.content}\"${if (item.tag.isNotBlank()) " с тегом: #${item.tag}" else ""}"
                                        ItemType.MUSIC -> "Добавлена новая музыка: \"${item.description}\"${if (item.tag.isNotBlank()) " с тегом: #${item.tag}" else ""}"
                                    }
                                }
                                else -> ""
                            }
                            val lastMoodLabel = state.data.selectedMoodIndex?.let {
                                EmojiScale.entries.getOrNull(it - 1)?.label
                            } ?: ""
                            val encodedText = android.net.Uri.encode(lastItemText)
                            val encodedMood = android.net.Uri.encode(lastMoodLabel)
                            navController.navigate("dainsleif_chat?context=$encodedText&mood=$encodedMood&originX=$x&originY=$y")
                        },
                        onImageClick = { selectedImageItem = it },
                        onWeeklyPointSelected = { point ->
                            scope.launch {
                                val label = EmojiScale.entries.find { it.emoji == point.mood }?.label ?: ""
                                val ruMonth = when (point.date.monthValue) {
                                    1 -> "января"
                                    2 -> "февраля"
                                    3 -> "марта"
                                    4 -> "апреля"
                                    5 -> "мая"
                                    6 -> "июня"
                                    7 -> "июля"
                                    8 -> "августа"
                                    9 -> "сентября"
                                    10 -> "октября"
                                    11 -> "ноября"
                                    12 -> "декабря"
                                    else -> ""
                                }
                                snackbarHostState.showSnackbar(
                                    message = "Настроение ${point.mood} ($label): ${point.date.dayOfMonth} $ruMonth"
                                )
                            }
                        },
                        onNavigate = { route ->
                            when {
                                route == "thoughts" -> onNavigateToPage(2)
                                route.startsWith("collection?editId=") -> {
                                    val id = route.removePrefix("collection?editId=").toLongOrNull()
                                    onNavigateToCollection(id)
                                }
                                route == "collection" -> onNavigateToCollection(null)
                                else -> navController.navigate(route)
                            }
                        }
                    )
                }
                is UiState.Error -> { /* Handled via Snackbar */ }
                is UiState.Loading -> { /* Handled by outer if */ }
            }
        }

        if (selectedImageItem != null) {
            ImageDetailDialog(
                item = selectedImageItem!!,
                onDismiss = { selectedImageItem = null },
                onEditClick = {
                    val item = selectedImageItem!!
                    selectedImageItem = null
                    onNavigateToCollection(item.id)
                }
            )
        }





        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.HomeContent(
    animatedVisibilityScope: AnimatedVisibilityScope,
    state: HomeState,
    selectedEmojiIndex: Int,
    onEmojiSelect: (Int) -> Unit,
    onMoodSave: () -> Unit,
    onMoodDelete: () -> Unit,
    onAskDainsleif: (Float, Float) -> Unit,
    onImageClick: (CollectionItem) -> Unit,
    onWeeklyPointSelected: (MoodPoint) -> Unit,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp)
    ) {
        GreetingSection(
            animatedVisibilityScope = animatedVisibilityScope,
            onAskDainsleif = onAskDainsleif
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "настроение сегодня",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        EmojiWheelPicker(
            selectedIndex = selectedEmojiIndex,
            onSelect = onEmojiSelect
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Button(
                onClick = onMoodSave,
                modifier = Modifier
                    .weight(0.78f)
                    .height(40.dp),
                shape = RoundedCornerShape(20.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = "отметить",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            androidx.compose.material3.Button(
                onClick = onMoodDelete,
                modifier = Modifier
                    .weight(0.22f)
                    .height(40.dp),
                shape = RoundedCornerShape(20.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Удалить отметку",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            MoodChart(
                points = state.weeklyMood,
                onPointSelected = onWeeklyPointSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        LatestSection(
            lastItem = state.lastItem,
            onNavigate = onNavigate
        )
        Spacer(modifier = Modifier.height(12.dp))

        ImagesSection(
            images = state.recentImages,
            onImageClick = onImageClick,
            modifier = Modifier.height(260.dp)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.GreetingSection(
    animatedVisibilityScope: AnimatedVisibilityScope,
    onAskDainsleif: (Float, Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                }
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "добро пожаловать в",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                letterSpacing = 0.06.em
            )
            Text(
                text = "твоё место",
                color = MaterialTheme.colorScheme.secondary,
                fontFamily = DefaultSc,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Звезда Дайнслейфа в правом верхнем углу
        var buttonPosition by androidx.compose.runtime.remember { mutableStateOf(Offset.Zero) }
        androidx.compose.material3.IconButton(
            onClick = { onAskDainsleif(buttonPosition.x, buttonPosition.y) },
            modifier = Modifier
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "chat_portal_background"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    resizeMode = androidx.compose.animation.SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    boundsTransform = { _, _ -> androidx.compose.animation.core.tween(durationMillis = 800, easing = androidx.compose.animation.core.FastOutSlowInEasing) }
                )
                .size(40.dp)
                .onGloballyPositioned { coordinates ->
                    val pos = coordinates.positionInWindow()
                    buttonPosition = Offset(pos.x + coordinates.size.width / 2f, pos.y + coordinates.size.height / 2f)
                }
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
                modifier = Modifier.size(20.dp)
            )
        }
    }
}



@Composable
fun LatestSection(
    lastItem: Any?,
    onNavigate: (String) -> Unit
) {
    Text(
        text = "последнее",
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 4.dp)
    )
    
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                if (lastItem != null) {
                    val (label, text) = when (lastItem) {
                        is Thought -> {
                            "Мысль:" to lastItem.text
                        }
                        is CollectionItem -> {
                            when (lastItem.type) {
                                ItemType.IMAGE -> "Образ:" to lastItem.tag
                                ItemType.MUSIC -> "Музыка:" to lastItem.tag
                                ItemType.QUOTE -> "Цитата:" to lastItem.content
                            }
                        }
                        else -> "" to ""
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text(
                            text = text,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "здесь пока ничего нет...",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic
                    )
                }
            }
            
            if (lastItem != null) {
                val route = when (lastItem) {
                    is Thought -> "thoughts"
                    is CollectionItem -> "collection?editId=${lastItem.id}"
                    else -> null
                }
                
                if (route != null) {
                    androidx.compose.material3.TextButton(
                        onClick = { onNavigate(route) },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "перейти",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImagesSection(
    images: List<CollectionItem>,
    onImageClick: (CollectionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Text(
        text = "образы",
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        val tiles = remember(images) {
            List(4) { index -> images.getOrNull(index) }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) { ImageTile(item = tiles[0], onClick = { tiles[0]?.let { onImageClick(it) } }) }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) { ImageTile(item = tiles[1], onClick = { tiles[1]?.let { onImageClick(it) } }) }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) { ImageTile(item = tiles[2], onClick = { tiles[2]?.let { onImageClick(it) } }) }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) { ImageTile(item = tiles[3], onClick = { tiles[3]?.let { onImageClick(it) } }) }
        }
    }
}

@Composable
fun ImageTile(item: CollectionItem?, onClick: () -> Unit = {}) {
    // Определяем модель: если путь начинается с '/' — это локальный файл, иначе URI
    val imageModel: Any? = remember(item?.content) {
        val content = item?.content ?: return@remember null
        if (content.startsWith("/")) {
            java.io.File(content)
        } else {
            content
        }
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (item != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        if (item != null && imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = item.tag,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
                error = rememberVectorPainter(Icons.Rounded.Image)
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(24.dp)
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
                .clickable(enabled = false, onClick = {})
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

@Composable
fun ImageDetailDialog(
    item: CollectionItem,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val haptic = LocalHapticFeedback.current

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Заголовок с кнопкой закрыть
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Просмотр образа",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DefaultSc
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                val imageModel: Any = remember(item.content) {
                    if (item.content.startsWith("/")) {
                        java.io.File(item.content)
                    } else {
                        item.content
                    }
                }

                // Изображение с ограниченной высотой, чтобы кнопки всегда оставались видны
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = item.tag,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        contentScale = ContentScale.Fit,
                        error = rememberVectorPainter(Icons.Rounded.Image)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Тег: ",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "#${item.tag}",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (item.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Описание:",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.description,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Добавлен: ${formatDate(item.createdAt)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Кнопка перехода в коллекцию для редактирования
                androidx.compose.material3.Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEditClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Перейти к образу",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

fun formatDate(timestamp: Long): String {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
        val date = dateTime.toLocalDate()
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val timeStr = dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        when (date) {
            today -> "сегодня, $timeStr"
            yesterday -> "вчера, $timeStr"
            else -> dateTime.format(DateTimeFormatter.ofPattern("dd MMMM, HH:mm", Locale.forLanguageTag("ru")))
        }
    } else {
        val date = java.util.Date(timestamp)
        val sdf = java.text.SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale.forLanguageTag("ru"))
        sdf.format(date)
    }
}
