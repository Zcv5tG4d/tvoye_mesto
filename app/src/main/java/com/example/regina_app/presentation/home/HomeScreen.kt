package com.example.regina_app.presentation.home

import android.os.Build
import com.example.regina_app.domain.model.MoodPoint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import com.example.regina_app.ui.theme.MainScreenColors
import com.example.regina_app.ui.components.CelestialBackground
import com.example.regina_app.ui.components.HeaderSection
import com.example.regina_app.ui.components.glassSurface
import com.example.regina_app.ui.components.homeGlassCard
import com.example.regina_app.ui.components.GlassCard
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource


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

                    val hazeState = remember { HazeState() }

                    CelestialBackground(
                        imageModifier = Modifier.hazeSource(state = hazeState)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(36.dp))

                            WelcomeHeader(
                                animatedVisibilityScope = animatedVisibilityScope,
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
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            GlassCard(
                                hazeState = hazeState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(129.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        MoodChart(
                                            points = state.data.weeklyMood,
                                            onPointSelected = { point ->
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
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(26.dp))

                            MoodBlock(
                                selectedEmojiIndex = currentSelectedIndex,
                                hazeState = hazeState,
                                onEmojiSelect = { currentSelectedIndex = it }
                            )
                            Spacer(modifier = Modifier.height(26.dp))

                            MarkRow(
                                onMoodSave = {
                                    viewModel.onMoodSelected(currentSelectedIndex)
                                    scope.launch { snackbarHostState.showSnackbar("Настроение отмечено!") }
                                },
                                onMoodDelete = {
                                    viewModel.deleteTodayMood()
                                    scope.launch { snackbarHostState.showSnackbar("Отметка удалена!") }
                                }
                            )
                            Spacer(modifier = Modifier.height(26.dp))

                            HomeLatestSection(
                                lastItem = state.data.lastItem,
                                hazeState = hazeState,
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
                            Spacer(modifier = Modifier.height(29.dp))

                            HomeImagesSection(
                                images = state.data.recentImages,
                                hazeState = hazeState,
                                onImageClick = { selectedImageItem = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.WelcomeHeader(
    animatedVisibilityScope: AnimatedVisibilityScope,
    onAskDainsleif: (Float, Float) -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        HeaderSection()

        var buttonPosition by remember { mutableStateOf(Offset.Zero) }
        androidx.compose.material3.IconButton(
            onClick = { onAskDainsleif(buttonPosition.x, buttonPosition.y) },
            modifier = Modifier
                .align(Alignment.TopEnd)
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
                .size(36.dp)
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
                            MainScreenColors.TitleGlow.copy(alpha = 0.85f),
                            MainScreenColors.TitlePurple.copy(alpha = 0.6f),
                        )
                    )
                )
                .border(BorderStroke(1.dp, MainScreenColors.GlassBorder), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Спросить Дайнслейфа",
                tint = Color.White.copy(alpha = 0.95f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ── Блок выбора настроения (эмодзи) ──────────────────────────────────────────
@Composable
private fun MoodBlock(
    selectedEmojiIndex: Int,
    hazeState: HazeState,
    onEmojiSelect: (Int) -> Unit
) {
    GlassCard(
        hazeState = hazeState,
        modifier = Modifier
            .fillMaxWidth()
            .height(97.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            EmojiWheelPicker(
                selectedIndex = selectedEmojiIndex,
                onSelect = onEmojiSelect,
                showLabel = true,
                edgeFadeColor = MainScreenColors.BackgroundDark.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

// ── Строка «отметить» + кнопка-стрелка ───────────────────────────────────────
@Composable
private fun MarkRow(
    onMoodSave: () -> Unit,
    onMoodDelete: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .homeGlassCard(cornerRadius = 49.dp, fillColor = MainScreenColors.MarkBarFill)
                    .clickable { onMoodSave() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "отметить",
                    color = MainScreenColors.TextPrimary,
                    fontSize = 12.sp,
                    fontFamily = DefaultSc,
                    fontWeight = FontWeight.Normal
                )
            }

            Box(
                modifier = Modifier
                    .width(50.dp)
                    .height(32.dp)
                    .homeGlassCard(cornerRadius = 49.dp, fillColor = MainScreenColors.MoodPillPink)
                    .clickable { onMoodDelete() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "←",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    fontFamily = DefaultSc,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─── Секция "последняя мысль" ──────────────────────────────────────────────

@Composable
fun HomeLatestSection(
    lastItem: Any?,
    hazeState: HazeState,
    onNavigate: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        GlassCard(
            hazeState = hazeState,
            modifier = Modifier
                .fillMaxWidth()
                .height(53.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "последняя мысль:",
                    color = MainScreenColors.TextSecondary.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontFamily = DefaultSc,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(start = 6.dp)
                )
                if (lastItem != null) {
                    val route = when (lastItem) {
                        is Thought -> "thoughts"
                        is CollectionItem -> "collection?editId=${lastItem.id}"
                        else -> null
                    }
                    if (route != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(89.dp)
                                .height(30.dp)
                                .homeGlassCard(cornerRadius = 49.dp, fillColor = MainScreenColors.ActionPillFill)
                                .clickable { onNavigate(route) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "перейти",
                                fontSize = 11.sp,
                                color = MainScreenColors.TextPrimary,
                                fontFamily = DefaultSc,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(89.dp)
                            .height(30.dp)
                            .homeGlassCard(cornerRadius = 49.dp, fillColor = MainScreenColors.GlassFillDark)
                    )
                }
            }
        }

        if (lastItem != null) {
            Spacer(modifier = Modifier.height(8.dp))
            GlassCard(
                hazeState = hazeState,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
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
                                color = MainScreenColors.TextSecondary,
                                fontSize = 11.sp,
                                fontFamily = DefaultSc,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Text(
                            text = text,
                            color = MainScreenColors.TextPrimary,
                            fontSize = 14.sp,
                            fontFamily = DefaultSc,
                            fontWeight = FontWeight.Light,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ─── Секция образов 2×2 ────────────────────────────────────────────────────

@Composable
fun HomeImagesSection(
    images: List<CollectionItem>,
    hazeState: HazeState,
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
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f).aspectRatio(194f / 138f)) {
                HomeImageTile(item = tiles[0], hazeState = hazeState, onClick = { tiles[0]?.let { onImageClick(it) } })
            }
            Box(modifier = Modifier.weight(1f).aspectRatio(194f / 138f)) {
                HomeImageTile(item = tiles[1], hazeState = hazeState, onClick = { tiles[1]?.let { onImageClick(it) } })
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f).aspectRatio(194f / 138f)) {
                HomeImageTile(item = tiles[2], hazeState = hazeState, onClick = { tiles[2]?.let { onImageClick(it) } })
            }
            Box(modifier = Modifier.weight(1f).aspectRatio(194f / 138f)) {
                HomeImageTile(item = tiles[3], hazeState = hazeState, onClick = { tiles[3]?.let { onImageClick(it) } })
            }
        }
    }
}

@Composable
fun HomeImageTile(item: CollectionItem?, hazeState: HazeState, onClick: () -> Unit = {}) {
    val imageModel: Any? = remember(item?.content) {
        val content = item?.content ?: return@remember null
        if (content.startsWith("/")) java.io.File(content) else content
    }
    GlassCard(
        hazeState = hazeState,
        modifier = Modifier
            .fillMaxSize()
            .then(if (item != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        if (item != null && imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = item.tag,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
                error = rememberVectorPainter(Icons.Rounded.Image)
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MainScreenColors.TextSecondary.copy(alpha = 0.3f),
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
