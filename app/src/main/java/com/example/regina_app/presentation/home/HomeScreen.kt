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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.regina_app.R
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.regina_app.domain.model.CollectionItem
import com.example.regina_app.domain.model.EmojiScale
import com.example.regina_app.domain.model.ItemType
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.presentation.components.EmojiWheelPicker
import com.example.regina_app.ui.theme.DefaultSc
import com.example.regina_app.util.DainsleifMiniLoader
import com.example.regina_app.util.LoadingView
import com.example.regina_app.util.UiState
import com.skydoves.landscapist.ImageOptions
import com.skydoves.landscapist.coil3.CoilImage
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.annotation.RequiresApi
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope

@OptIn(ExperimentalSharedTransitionApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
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
                        state.data.selectedMoodIndex?.let { currentSelectedIndex = it }
                    }

                    Frame1(
                        animatedVisibilityScope = animatedVisibilityScope,
                        state = state.data,
                        selectedEmojiIndex = currentSelectedIndex,
                        onEmojiSelect = { currentSelectedIndex = it },
                        onMoodSave = {
                            viewModel.onMoodSelected(currentSelectedIndex)
                            scope.launch { snackbarHostState.showSnackbar("Настроение отмечено!") }
                        },
                        onMoodDelete = {
                            viewModel.deleteTodayMood()
                            scope.launch { snackbarHostState.showSnackbar("Отметка удалена!") }
                        },
                        onAskDainsleif = { x, y ->
                            val lastItemText = when (val item = state.data.lastItem) {
                                is Thought -> item.text
                                is CollectionItem -> when (item.type) {
                                    ItemType.IMAGE -> {
                                        val tagText = if (item.tag.isNotBlank()) " с тегом: #${item.tag}" else ""
                                        val descText = if (item.description.isNotBlank()) " и описанием: \"${item.description}\"" else ""
                                        "Добавлен новый образ$tagText$descText"
                                    }
                                    ItemType.QUOTE -> "Добавлена новая цитата: \"${item.content}\"${if (item.tag.isNotBlank()) " с тегом: #${item.tag}" else ""}"
                                    ItemType.MUSIC -> "Добавлена новая музыка: \"${item.description}\"${if (item.tag.isNotBlank()) " с тегом: #${item.tag}" else ""}"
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
                                    1 -> "января"; 2 -> "февраля"; 3 -> "марта"; 4 -> "апреля"
                                    5 -> "мая"; 6 -> "июня"; 7 -> "июля"; 8 -> "августа"
                                    9 -> "сентября"; 10 -> "октября"; 11 -> "ноября"; 12 -> "декабря"
                                    else -> ""
                                }
                                snackbarHostState.showSnackbar("Настроение ${point.mood} ($label): ${point.date.dayOfMonth} $ruMonth")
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
                is UiState.Error -> {}
                is UiState.Loading -> {}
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

// ─── Frame1 — новый дизайн-контейнер со всей логикой старого экрана ──────────

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.Frame1(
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
            .fillMaxWidth()
            .fillMaxHeight()
            .background(
                color = Color(0xFFFFFFFF),
            )
    ) {
        Box {
            // Фоновое изображение
            Image(
                painter = painterResource(id = R.drawable.celestial_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // Полупрозрачный оверлей чтобы текст читался
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xAA0D0A1B))
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .clip(shape = RoundedCornerShape(40.dp))
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 8.dp)
                ) {
            // ─── Заголовок ───────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ -> change.consume() }
                    }
            ) {
                // Кнопка Дайнслейфа — справа, не трогаем
                var buttonPosition by remember { mutableStateOf(Offset.Zero) }
                androidx.compose.material3.IconButton(
                    onClick = { onAskDainsleif(buttonPosition.x, buttonPosition.y) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "chat_portal_background"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                            boundsTransform = { _, _ ->
                                androidx.compose.animation.core.tween(
                                    durationMillis = 800,
                                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                                )
                            }
                        )
                        .size(40.dp)
                        .onGloballyPositioned { coordinates ->
                            val pos = coordinates.positionInWindow()
                            buttonPosition = Offset(
                                pos.x + coordinates.size.width / 2f,
                                pos.y + coordinates.size.height / 2f
                            )
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFF007F),
                                    Color(0xFF7B1FA2),
                                    Color(0xFF00E5FF)
                                )
                            )
                        )
                        .border(BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.8f)), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Спросить Дайнслейфа",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Центрированный заголовок
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "добро пожаловать в",
                        color = Color(0xFFD4C9FF).copy(alpha = 0.6f),
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Light,
                        fontSize = 13.sp,
                        letterSpacing = 0.08.em,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Левая светящаяся искра
                        Text(
                            text = "✦",
                            color = Color(0xFFD4C9FF),
                            fontSize = 24.sp,
                            modifier = Modifier.graphicsLayer { rotationZ = -15f },
                            style = androidx.compose.ui.text.TextStyle(
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = Color(0xFF8C76EC),
                                    blurRadius = 16f
                                )
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "твоё место",
                            color = Color(0xFFD4C9FF),
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.ExtraLight,
                            fontSize = 32.sp,
                            letterSpacing = 0.02.em,
                            textAlign = TextAlign.Center,
                            style = androidx.compose.ui.text.TextStyle(
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = Color(0xFF8C76EC).copy(alpha = 0.8f),
                                    blurRadius = 20f
                                )
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        // Правая светящаяся искра
                        Text(
                            text = "✦",
                            color = Color(0xFFD4C9FF),
                            fontSize = 16.sp,
                            modifier = Modifier.graphicsLayer { rotationZ = 15f },
                            style = androidx.compose.ui.text.TextStyle(
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = Color(0xFF8C76EC),
                                    blurRadius = 12f
                                )
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ─── Emoji-пикер в glassmorphism-контейнере ──────────────────
            Surface(
                color = Color(0x771E1B2E),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.15f)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                EmojiWheelPicker(
                    selectedIndex = selectedEmojiIndex,
                    onSelect = onEmojiSelect
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ─── Кнопки «отметить» и «удалить» ──────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0x77252237),
                    shape = RoundedCornerShape(23.dp),
                    border = BorderStroke(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.15f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clickable { onMoodSave() }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "отметить",
                            color = Color(0xFFD4C9FF),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = 0.04.em
                        )
                    }
                }

                Surface(
                    color = Color(0xFF8F3D68).copy(alpha = 0.85f),
                    shape = RoundedCornerShape(23.dp),
                    border = BorderStroke(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.2f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable { onMoodDelete() }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Удалить отметку",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ─── График настроения за неделю ─────────────────────────────
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Surface(
                    color = Color(0x771E1B2E),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.15f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        MoodChart(
                            points = state.weeklyMood,
                            onPointSelected = onWeeklyPointSelected,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // ─── Последняя мысль / запись ─────────────────────────────────
            HomeLatestSection(
                lastItem = state.lastItem,
                onNavigate = onNavigate
            )
            Spacer(modifier = Modifier.height(14.dp))

            // ─── Сетка образов 2×2 ───────────────────────────────────────
            HomeImagesSection(
                images = state.recentImages,
                onImageClick = onImageClick,
                modifier = Modifier.height(280.dp)
            )
                }
            }
        }
    }
}

// ─── Секция "последняя мысль" ──────────────────────────────────────────────

@Composable
fun HomeLatestSection(
    lastItem: Any?,
    onNavigate: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "последняя мысль:",
            color = Color(0xFF9E8FFF).copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Light,
            letterSpacing = 0.04.em
        )
        if (lastItem != null) {
            val route = when (lastItem) {
                is Thought -> "thoughts"
                is CollectionItem -> "collection?editId=${lastItem.id}"
                else -> null
            }
            if (route != null) {
                Surface(
                    color = Color(0x77252237),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.15f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(28.dp)
                        .clickable { onNavigate(route) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(
                            text = "перейти",
                            fontSize = 12.sp,
                            color = Color(0xFFB5A9EC),
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Light
                        )
                    }
                }
            }
        }
    }

    Surface(
        color = Color(0x771E1B2E),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.15f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            if (lastItem != null) {
                val (label, text) = when (lastItem) {
                    is Thought -> "" to lastItem.text
                    is CollectionItem -> when (lastItem.type) {
                        ItemType.IMAGE -> "образ:" to lastItem.tag
                        ItemType.MUSIC -> "музыка:" to lastItem.tag
                        ItemType.QUOTE -> "" to lastItem.content
                    }
                    else -> "" to ""
                }
                Column {
                    if (label.isNotBlank()) {
                        Text(
                            text = label,
                            color = Color(0xFF8C76EC),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = text,
                        color = Color(0xFFD4C9FF),
                        fontSize = 14.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Light,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "здесь пока ничего нет...",
                    color = Color(0xFF9E8FFF).copy(alpha = 0.4f),
                    fontSize = 14.sp,
                    fontStyle = FontStyle.Italic,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Light
                )
            }
        }
    }
}

// ─── Секция образов 2×2 ────────────────────────────────────────────────────

@Composable
fun HomeImagesSection(
    images: List<CollectionItem>,
    onImageClick: (CollectionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        val tiles = remember(images) { List(4) { index -> images.getOrNull(index) } }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                HomeImageTile(item = tiles[0], onClick = { tiles[0]?.let { onImageClick(it) } })
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                HomeImageTile(item = tiles[1], onClick = { tiles[1]?.let { onImageClick(it) } })
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                HomeImageTile(item = tiles[2], onClick = { tiles[2]?.let { onImageClick(it) } })
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                HomeImageTile(item = tiles[3], onClick = { tiles[3]?.let { onImageClick(it) } })
            }
        }
    }
}

@Composable
fun HomeImageTile(item: CollectionItem?, onClick: () -> Unit = {}) {
    val imageModel: Any? = remember(item?.content) {
        val content = item?.content ?: return@remember null
        if (content.startsWith("/")) java.io.File(content) else content
    }
    Surface(
        color = Color(0x771E1B2E),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.15f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxSize()
            .then(if (item != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        if (item != null && imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = item.tag,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop,
                error = rememberVectorPainter(Icons.Rounded.Image)
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = Color(0xFF2A2740),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

// ─── Диалог просмотра образа ───────────────────────────────────────────────

@Composable
fun ImageDetailDialog(
    item: CollectionItem,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF1E1B2E),
            border = BorderStroke(1.5.dp, Color(0xFFB5A9EC).copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Просмотр образа",
                        color = Color(0xFFB5A9EC),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DefaultSc
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = Color(0xFF9E8FFF)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                val imageModel: Any = remember(item.content) {
                    if (item.content.startsWith("/")) java.io.File(item.content) else item.content
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(0.5.dp, Color(0xFF2A2740))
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Тег: ",
                            color = Color(0xFF9E8FFF),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "#${item.tag}",
                            color = Color(0xFF8C76EC),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (item.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Описание:",
                            color = Color(0xFF9E8FFF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.description,
                            color = Color(0xFFD4C9FF),
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Добавлен: ${formatDate(item.createdAt)}",
                        color = Color(0xFF9E8FFF).copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                androidx.compose.material3.Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEditClick()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF8C76EC)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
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

// ─── Вспомогательная функция ───────────────────────────────────────────────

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
