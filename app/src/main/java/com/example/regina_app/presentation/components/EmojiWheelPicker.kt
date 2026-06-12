package com.example.regina_app.presentation.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.launch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.regina_app.domain.model.EmojiScale
import com.example.regina_app.ui.theme.DefaultSc

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EmojiWheelPicker(
    selectedIndex: Int, // 1..10
    onSelect: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    edgeFadeColor: Color = Color(0xFF241E50).copy(alpha = 0.6f),
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val entries = EmojiScale.entries
    val totalEntries = entries.size // 10

    // Изоляция скроллинга: поглощаем горизонтальный overscroll,
    // чтобы родительский HorizontalPager не перехватывал управление.
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return if (available.x != 0f) {
                    Offset(available.x, 0f)
                } else {
                    Offset.Zero
                }
            }
        }
    }

    // Бесконечный скролл
    val startPosition = Int.MAX_VALUE / 2
    // Находим правильный начальный индекс для скролла, чтобы выбранный элемент был по центру
    val initialScrollIndex = startPosition - (startPosition % totalEntries) + (selectedIndex - 1)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // Вычисляем текущий центральный элемент по позиции скролла
    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                selectedIndex - 1
            } else {
                val containerCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                // Первый элемент заведомо существует — isEmpty уже проверен выше
                var closestItem = visibleItems[0]
                var minDistance = kotlin.math.abs(closestItem.offset + closestItem.size / 2 - containerCenter)
                
                for (i in 1 until visibleItems.size) {
                    val item = visibleItems[i]
                    val itemCenter = item.offset + item.size / 2
                    val distance = kotlin.math.abs(itemCenter - containerCenter)
                    if (distance < minDistance) {
                        minDistance = distance
                        closestItem = item
                    }
                }
                closestItem.index % totalEntries
            }
        }
    }

    // Вызываем коллбек и виброотклик при смене центрального элемента
    // centerIndex — 0-based (0..9), selectedIndex — 1-based (1..10)
    LaunchedEffect(centerIndex) {
        val newSelected = centerIndex + 1
        if (newSelected != selectedIndex) {
            onSelect(newSelected)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            contentAlignment = Alignment.Center
        ) {
            val sidePadding = maxWidth / 2 - 25.dp

            // LazyRow для колеса
            LazyRow(
                state = listState,
                flingBehavior = snapBehavior,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollConnection),
                contentPadding = PaddingValues(horizontal = sidePadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    count = Int.MAX_VALUE,
                    key = { it }
                ) { index ->
                    val itemRealIndex = index % totalEntries
                    val emojiItem = entries[itemRealIndex]

                    // Рендерим эмодзи с динамическим масштабом и прозрачностью на GPU
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(index)
                                }
                            }
                            .graphicsLayer {
                                val layoutInfo = listState.layoutInfo
                                val visibleItems = layoutInfo.visibleItemsInfo
                                
                                var matchedItem: androidx.compose.foundation.lazy.LazyListItemInfo? = null
                                for (i in 0 until visibleItems.size) {
                                    val item = visibleItems[i]
                                    if (item.index == index) {
                                        matchedItem = item
                                        break
                                    }
                                }
                                
                                if (matchedItem == null) {
                                    alpha = 0.2f
                                    scaleX = 0.6f
                                    scaleY = 0.6f
                                } else {
                                    val containerCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                                    val itemCenter = matchedItem.offset + matchedItem.size / 2
                                    val distanceFromCenter = kotlin.math.abs(itemCenter - containerCenter).toFloat()
                                    val viewportHalf = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset) / 2f
                                    val maxDistance = viewportHalf

                                    val fraction = (1f - (distanceFromCenter / maxDistance).coerceIn(0f, 1f))
                                    
                                    val scale = 0.6f + 0.4f * fraction
                                    val computedAlpha = 0.2f + 0.8f * fraction
                                    
                                    alpha = computedAlpha
                                    scaleX = scale
                                    scaleY = scale
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emojiItem.emoji,
                            fontSize = 28.sp // Фиксированный базовый размер, масштабируемый GPU
                        )
                    }
                }
            }

            // Градиентные маски поверх колеса по краям: от фонового к прозрачному
            val backgroundThemeColor = edgeFadeColor
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(backgroundThemeColor, Color.Transparent)
                            )
                        )
                )
                Spacer(modifier = Modifier.weight(2f))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, backgroundThemeColor)
                            )
                        )
                )
            }

            // Тонкое кольцо для выделения центрального эмодзи
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .border(1.dp, Color(0xFFB5A9EC).copy(alpha = 0.3f), CircleShape)
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            val activeItem = entries[centerIndex.coerceIn(0, totalEntries - 1)]
            AnimatedContent(
                targetState = activeItem.label,
                transitionSpec = {
                    fadeIn().togetherWith(fadeOut())
                },
                label = "MoodLabel"
            ) { labelText ->
                Text(
                    text = labelText,
                    color = Color(0xFFBBAEEE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }
    }
}
