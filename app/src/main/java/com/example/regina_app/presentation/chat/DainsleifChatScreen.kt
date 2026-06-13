package com.example.regina_app.presentation.chat

import kotlinx.coroutines.launch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.EnterExitState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.regina_app.ui.theme.DefaultSc
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.regina_app.domain.model.ChatMessage
import com.example.regina_app.domain.model.MessageAction
import com.example.regina_app.domain.repository.LocalModelStatus
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition

// Вынесенные формы (Shapes) для оптимизации аллокаций памяти при рекомпозиции
private val ChatHeaderShape = RoundedCornerShape(20.dp)
private val MessageBubbleUserShape = RoundedCornerShape(
    topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 2.dp
)
private val MessageBubbleDainsleifShape = RoundedCornerShape(
    topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 16.dp
)
private val ActionSuggestionShape = RoundedCornerShape(12.dp)
private val TypingIndicatorShape = RoundedCornerShape(
    topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 16.dp
)
private val ChatInputBarShape = RoundedCornerShape(24.dp)
private val TextFieldShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.DainsleifChatScreen(
    navController: NavController,
    animatedVisibilityScope: AnimatedVisibilityScope,
    initialContext: String?,
    initialMood: String?,
    viewModel: DainsleifChatViewModel = hiltViewModel(),
    settingsViewModel: com.example.regina_app.presentation.settings.SettingsViewModel = hiltViewModel()
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isDarkTheme by settingsViewModel.darkTheme.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val localModelStatus by viewModel.localModelStatus.collectAsStateWithLifecycle()
    val isApiKeyAvailable by viewModel.isApiKeyAvailable.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Уведомление когда API-ключ не задан
    LaunchedEffect(Unit) {
        viewModel.apiKeyMissing.collect {
            snackbarHostState.showSnackbar(
                message = "Функционал ограничен базовой моделью. Добавьте Gemini API-ключ в Настройках.",
                duration = SnackbarDuration.Long
            )
        }
    }

    val lazyListState = rememberLazyListState()

    val topBarAlpha = remember { Animatable(0f) }
    val listAlpha = remember { Animatable(0f) }
    val inputAlpha = remember { Animatable(0f) }

    // Анимация плавного появления UI элементов параллельно с раскрытием портала
    var backgroundReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150) // Даем фору началу расширения круга
        backgroundReady = true
        // Плавное появление всех UI элементов в параллели
        launch { topBarAlpha.animateTo(1f, tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
        launch { inputAlpha.animateTo(1f, tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
        kotlinx.coroutines.delay(80)
        listAlpha.animateTo(1f, tween(300))
    }

    // Использование встроенной анимации перехода NavHost для управления видимостью контента.
    // При выходе (закрытии) контент полностью исчезает за первые 150мс, оставляя время для красивого сворачивания портала.
    val contentAlpha by animatedVisibilityScope.transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                tween(durationMillis = 300, delayMillis = 150, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            } else {
                tween(durationMillis = 150, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            }
        },
        label = "content_alpha"
    ) { state ->
        if (state == EnterExitState.Visible) 1f else 0f
    }

    // Инициализируем VM пока идёт анимация портала, результат готов к его концу
    LaunchedEffect(initialContext, initialMood) {
        kotlinx.coroutines.delay(150)
        viewModel.initialize(initialContext, initialMood)
    }

    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    val cosmicBackground = remember(isDarkTheme) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0F0B1E),
                    Color(0xFF060913),
                    Color(0xFF000000)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF5F0FF),
                    Color(0xFFF5F0FF),
                    Color(0xFFF5F0FF)
                )
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "chat_portal_background"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    resizeMode = androidx.compose.animation.SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    boundsTransform = { _, _ -> androidx.compose.animation.core.tween(durationMillis = 350, easing = androidx.compose.animation.core.FastOutSlowInEasing) }
                )
                .fillMaxSize()
                .background(cosmicBackground)
        ) {
            // Фон только после окончания портала + 50ms
            if (backgroundReady) {
                if (isDarkTheme) { StarBackground() } else { LightAuraBackground() }
            }
        }

        // Контент: полностью прозрачен пока идёт портал, появляется после
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(alpha = contentAlpha)
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 16.dp)
        ) {
            Box(modifier = Modifier.graphicsLayer(alpha = topBarAlpha.value)) {
                    ChatHeader(
                        navController = navController,
                        isDarkTheme = isDarkTheme,
                        localModelStatus = localModelStatus,
                        isApiKeyAvailable = isApiKeyAvailable,
                        onThemeToggle = {
                            settingsViewModel.setDarkTheme(!isDarkTheme)
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        },
                        onClearChat = {
                            viewModel.clearChatHistory()
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        }
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer(alpha = listAlpha.value),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(messages) { message ->
                        MessageItem(
                            isDarkTheme = isDarkTheme,
                            message = message,
                            onActionClick = { action ->
                                viewModel.executeAction(message.id, action)
                            }
                        )
                    }

                    if (isLoading) {
                        item {
                            TypingIndicator(isDarkTheme = isDarkTheme)
                        }
                    }
                }

                Box(modifier = Modifier.graphicsLayer(alpha = inputAlpha.value)) {
                    ChatInputBar(
                        isDarkTheme = isDarkTheme,
                        text = inputText,
                        onTextChange = { inputText = it },
                        onSendClick = {
                            if (inputText.isNotBlank()) {
                                viewModel.sendMessage(inputText)
                                inputText = ""
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
            }
        // Snackbar поверх всего контента — сообщение об ограниченном функционале
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )
    }
}

@Composable
fun ChatHeader(
    navController: NavController,
    isDarkTheme: Boolean,
    localModelStatus: LocalModelStatus,
    isApiKeyAvailable: Boolean,
    onThemeToggle: () -> Unit,
    onClearChat: () -> Unit
) {
    val textColor = if (isDarkTheme) Color(0xFFE0B0FF) else Color(0xFF673AB7)
    val cardColor = if (isDarkTheme) Color(0xFF1A1A2E).copy(alpha = 0.8f) else Color(0xFFFFFFFF).copy(alpha = 0.85f)

    // Приоритет: если API-ключ задан — показываем онлайн статус.
    // Если API-ключ не задан — показываем статус локальной модели Nano.
    val (statusText, statusColor) = when {
        isApiKeyAvailable -> "Онлайн ИИ активен ★" to Color(0xFF42A5F5)
        localModelStatus is LocalModelStatus.Ready -> "Локальный ИИ активен ✦" to Color(0xFF66BB6A)
        localModelStatus is LocalModelStatus.Downloading -> "Скачивание ИИ ${(localModelStatus).progressPercent}%" to Color(0xFF42A5F5)
        localModelStatus is LocalModelStatus.Initializing -> "Пробуждение ИИ..." to Color(0xFFAB47BC)
        localModelStatus is LocalModelStatus.DownloadPending -> "Скачивание в очереди" to Color(0xFFFFA726)
        localModelStatus is LocalModelStatus.NotSupported -> "Без локального ИИ" to if (isDarkTheme) Color(0xFFAAAAE0) else Color(0xFF9E9E9E)
        localModelStatus is LocalModelStatus.Failed -> "Ошибка ИИ" to Color(0xFFFF6B6B)
        else -> "Хранитель ветви" to if (isDarkTheme) Color(0xFFAAAAE0) else Color(0xFF9E9E9E)
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ChatHeaderShape)
            .background(cardColor)
            .border(1.dp, if (isDarkTheme) Color(0xFF4A148C).copy(alpha = 0.5f) else Color(0xFFE1BEE7), ChatHeaderShape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { navController.popBackStack() }
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = textColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "Дайнслейф",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    fontFamily = DefaultSc
                )
                Text(
                    text = statusText,
                    fontSize = 12.sp,
                    color = statusColor,
                    fontFamily = DefaultSc
                )
            }
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClearChat) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Delete,
                    contentDescription = "Очистить чат",
                    tint = textColor.copy(alpha = 0.8f)
                )
            }
            IconButton(onClick = onThemeToggle) {
                Icon(
                    imageVector = if (isDarkTheme) androidx.compose.material.icons.Icons.Default.LightMode else androidx.compose.material.icons.Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme",
                    tint = textColor
                )
            }
        }
    }
}

@Composable
fun StarBackground() {
    val stars = remember {
        List(45) {
            Pair(
                kotlin.random.Random.nextFloat(),
                kotlin.random.Random.nextFloat()
            )
        }
    }

    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition()
    val starAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.8f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(2000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        )
    )

    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        stars.forEach { (x, y) ->
            drawCircle(
                color = Color.White.copy(alpha = starAlpha),
                radius = size.minDimension * 0.002f,
                center = androidx.compose.ui.geometry.Offset(x * size.width, y * size.height)
            )
        }
    }
}

@Composable
fun MessageItem(
    isDarkTheme: Boolean,
    message: ChatMessage,
    onActionClick: (MessageAction) -> Unit
) {
    val bubbleShape = if (message.isUser) MessageBubbleUserShape else MessageBubbleDainsleifShape

    val bubbleBackground = remember(message.isUser, isDarkTheme) {
        if (message.isUser) {
            if (isDarkTheme) Brush.horizontalGradient(listOf(Color(0xFF673AB7).copy(alpha = 0.25f), Color(0xFF512DA8).copy(alpha = 0.35f)))
            else Brush.horizontalGradient(listOf(Color(0xFFD1C4E9).copy(alpha = 0.6f), Color(0xFFB39DDB).copy(alpha = 0.4f)))
        } else {
            if (isDarkTheme) Brush.horizontalGradient(listOf(Color(0xFF1A237E).copy(alpha = 0.25f), Color(0xFF263238).copy(alpha = 0.3f)))
            else Brush.horizontalGradient(listOf(Color(0xFFBBDEFB).copy(alpha = 0.6f), Color(0xFF90CAF9).copy(alpha = 0.4f)))
        }
    }

    val borderColor = if (message.isUser) {
        if (isDarkTheme) Color(0xFFFFD700).copy(alpha = 0.25f) else Color(0xFFFFA000).copy(alpha = 0.4f)
    } else {
        if (isDarkTheme) Color(0xFF00E5FF).copy(alpha = 0.2f) else Color(0xFF0091EA).copy(alpha = 0.3f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .clip(bubbleShape)
                .background(bubbleBackground)
                .border(0.5.dp, borderColor, bubbleShape)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = message.text,
                color = if (isDarkTheme) { if (message.isUser) Color(0xFFF3E5F5) else Color(0xFFECEFF1) } else Color(0xFF1C1C1C),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontFamily = DefaultSc,
                fontStyle = if (message.isUser) FontStyle.Normal else FontStyle.Italic
            )
        }

        if (message.suggestedAction != null && !message.isActionExecuted) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(0.85f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionSuggestionButton(
                    text = when (message.suggestedAction) {
                        is MessageAction.AddThought -> "Запомнить"
                        is MessageAction.SetMood -> "Записать настроение"
                    },
                    icon = Icons.Default.Info,
                    isDarkTheme = isDarkTheme,
                    onClick = { onActionClick(message.suggestedAction) }
                )
            }
        }
    }
}

@Composable
fun ActionSuggestionButton(
    text: String,
    icon: ImageVector,
    isDarkTheme: Boolean,
    onClick: () -> Unit
) {
    val buttonColor = if (isDarkTheme) Color(0xFF311B92).copy(alpha = 0.4f) else Color(0xFFEDE7F6).copy(alpha = 0.8f)
    val contentColor = if (isDarkTheme) Color(0xFFE0B0FF) else Color(0xFF673AB7)
    val borderColor = if (isDarkTheme) Color(0xFFB388FF).copy(alpha = 0.3f) else Color(0xFFD1C4E9)

    Surface(
        color = buttonColor,
        shape = ActionSuggestionShape,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, borderColor),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = DefaultSc
            )
        }
    }
}

@Composable
fun TypingIndicator(isDarkTheme: Boolean) {
    val dotColor = if (isDarkTheme) Color(0xFF00E5FF) else Color(0xFF673AB7)
    val bubbleColor = if (isDarkTheme) Color(0xFF1A237E).copy(alpha = 0.15f) else Color(0xFFBBDEFB).copy(alpha = 0.4f)
    val borderColor = if (isDarkTheme) Color(0xFF00E5FF).copy(alpha = 0.1f) else Color(0xFF0091EA).copy(alpha = 0.2f)

    val infiniteTransition = rememberInfiniteTransition(label = "TypingIndicator")

    @Composable
    fun animateDotOffset(delayMillis: Int): State<Float> {
        return infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -6f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 600,
                    delayMillis = delayMillis,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "DotOffset"
        )
    }

    val dot1Offset by animateDotOffset(0)
    val dot2Offset by animateDotOffset(150)
    val dot3Offset by animateDotOffset(300)

    Box(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .clip(TypingIndicatorShape)
            .background(bubbleColor)
            .border(0.5.dp, borderColor, TypingIndicatorShape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer { translationY = dot1Offset.dp.toPx() }
                    .background(dotColor, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer { translationY = dot2Offset.dp.toPx() }
                    .background(dotColor, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer { translationY = dot3Offset.dp.toPx() }
                    .background(dotColor, CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInputBar(
    isDarkTheme: Boolean,
    text: String,
    onTextChange: (String) -> Unit,
    onSendClick: () -> Unit
) {
    val colors = TextFieldDefaults.colors(
        focusedTextColor = if (isDarkTheme) Color(0xFFECEFF1) else Color(0xFF1C1C1C),
        unfocusedTextColor = if (isDarkTheme) Color(0xFFECEFF1) else Color(0xFF1C1C1C),
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
    )

    Surface(
        color = if (isDarkTheme) Color(0xFF0F0B1E).copy(alpha = 0.9f) else Color(0xFFFFFFFF).copy(alpha = 0.9f),
        modifier = Modifier.fillMaxWidth(),
        shape = ChatInputBarShape,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .weight(1f)
                    .background(if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color(0xFFF5F5F5), TextFieldShape),
                placeholder = {
                    Text(
                        "Задайте вопрос...",
                        color = if (isDarkTheme) Color(0xFFB39DDB).copy(alpha = 0.6f) else Color(0xFF9E9E9E),
                        fontFamily = DefaultSc
                    )
                },
                colors = colors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                singleLine = true
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onSendClick,
                modifier = Modifier
                    .size(48.dp)
                    .background(if (text.isNotBlank()) { if (isDarkTheme) Color(0xFF673AB7) else Color(0xFF7E57C2) } else { if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color(0xFFF5F5F5) }, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (text.isNotBlank()) { if (isDarkTheme) Color(0xFFE0B0FF) else Color.White } else { if (isDarkTheme) Color.White.copy(alpha = 0.3f) else Color(0xFF9E9E9E) },
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}


@Composable
fun LightAuraBackground() {
    val blobColors = listOf(
        Color(0xFFC9B8F0), // lavender
        Color(0xFFF0C4B8), // peach
        Color(0xFFB8D4F0), // blue
        Color(0xFFF0B8D4)  // rose
    )
    val dotColors = listOf(
        Color(0xFF8B6DB0), // soft purple
        Color(0xFFC4A882)  // gold
    )

    val blobs = remember {
        List(6) {
            MistyBlob(
                x = kotlin.random.Random.nextFloat(),
                y = kotlin.random.Random.nextFloat(),
                // 200-350dp converted to roughly pixels (assuming avg density ~2.5, so 500-875px)
                radius = kotlin.random.Random.nextFloat() * 400f + 500f,
                color = blobColors[kotlin.random.Random.nextInt(blobColors.size)],
                phase = kotlin.random.Random.nextFloat() * 2 * Math.PI.toFloat(),
                duration = kotlin.random.Random.nextInt(6000) + 8000 // 8 to 14 seconds
            )
        }
    }

    val dots = remember {
        List(50) {
            TinyDot(
                x = kotlin.random.Random.nextFloat(),
                y = kotlin.random.Random.nextFloat(),
                phase = kotlin.random.Random.nextFloat() * 2 * Math.PI.toFloat(),
                duration = kotlin.random.Random.nextInt(3000) + 2000, // 2000-5000ms
                color = dotColors[kotlin.random.Random.nextInt(dotColors.size)],
                // 2-4dp converted to roughly 5-10px
                radius = kotlin.random.Random.nextFloat() * 5f + 5f
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "LightAura")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100000000f,
        animationSpec = infiniteRepeatable(
            animation = tween(100000000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Time"
    )

    val blobBrushes = remember(blobs) {
        blobs.map { blob ->
            Brush.radialGradient(
                colors = listOf(blob.color, blob.color.copy(alpha = 0f)),
                center = androidx.compose.ui.geometry.Offset.Zero,
                radius = blob.radius
            )
        }
    }

    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height

        // Draw misty blobs
        blobs.forEachIndexed { index, blob ->
            // Calculate drift using time and sine wave to avoid separate animators
            val driftAngle = (time / blob.duration) * 2 * Math.PI + blob.phase
            val drift = (Math.sin(driftAngle).toFloat() + 1f) / 2f
            
            val offsetX = (drift - 0.5f) * 200f * Math.cos(blob.phase.toDouble()).toFloat()
            val offsetY = (drift - 0.5f) * 200f * Math.sin(blob.phase.toDouble()).toFloat()
            
            val pulse = (Math.sin(time / (blob.duration * 0.8) * Math.PI * 2 + blob.phase).toFloat() + 1f) / 2f
            val alpha = 0.45f + 0.20f * pulse
            
            translate(left = blob.x * width + offsetX, top = blob.y * height + offsetY) {
                drawCircle(
                    brush = blobBrushes[index],
                    radius = blob.radius,
                    center = androidx.compose.ui.geometry.Offset.Zero,
                    alpha = alpha
                )
            }
        }

        // Draw tiny dots (stars)
        dots.forEach { dot ->
            val pulse = (Math.sin(time / dot.duration * Math.PI * 2 + dot.phase).toFloat() + 1f) / 2f
            // Oscillates 0.2 to 0.7
            val alpha = 0.2f + 0.5f * pulse
            
            drawCircle(
                color = dot.color.copy(alpha = alpha),
                radius = dot.radius,
                center = androidx.compose.ui.geometry.Offset(dot.x * width, dot.y * height)
            )
        }
    }
}

private data class MistyBlob(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val phase: Float,
    val duration: Int
)

private data class TinyDot(
    val x: Float,
    val y: Float,
    val phase: Float,
    val duration: Int,
    val color: Color,
    val radius: Float
)
