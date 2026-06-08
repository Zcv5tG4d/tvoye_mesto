package com.example.regina_app.presentation.splash

import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.regina_app.R
import android.app.Activity
import android.view.View
import android.view.Window
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
fun SplashScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val videoUri = remember {
        Uri.parse("android.resource://${context.packageName}/${R.raw.splash_video}")
    }

    // Скрываем системные бары (StatusBar и NavigationBar) для полного экрана
    val window = (context as? Activity)?.window
    if (window != null) {
        DisposableEffect(Unit) {
            val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
            windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            
            onDispose {
                windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onDismiss()
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                // Создаём VideoView без URI — лёгкая операция, не блокирует UI
                val vv = VideoView(ctx)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vv.setAudioFocusRequest(android.media.AudioManager.AUDIOFOCUS_NONE)
                }
                // Отключаем фокус в режиме касания, чтобы первый же клик срабатывал мгновенно, а не тратился на получение фокуса
                vv.isFocusable = false
                vv.isFocusableInTouchMode = false
                
                // Напрямую вешаем клик на VideoView, чтобы клик не поглощался native-слоем на новых SDK
                vv.setOnClickListener {
                    onDismiss()
                }
                // Храним ссылку на listener для корректной очистки
                var layoutListener: View.OnLayoutChangeListener? = null
                // Откладываем тяжёлую инициализацию MediaPlayer на следующий кадр
                Handler(Looper.getMainLooper()).post {
                    vv.setVideoURI(videoUri)
                    vv.setOnPreparedListener { mediaPlayer ->
                        mediaPlayer.isLooping = true
                        mediaPlayer.setVolume(0f, 0f) // Без аудио — быстрее старт
                        
                        // Слушатель для масштабирования видео — сохраняем ссылку
                        layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                            val videoWidth = mediaPlayer.videoWidth.toFloat()
                            val videoHeight = mediaPlayer.videoHeight.toFloat()
                            val viewWidth = vv.width.toFloat()
                            val viewHeight = vv.height.toFloat()
                            
                            if (videoWidth > 0 && videoHeight > 0 && viewWidth > 0 && viewHeight > 0) {
                                val sX = viewWidth / videoWidth
                                val sY = viewHeight / videoHeight
                                val scale = maxOf(sX, sY)
                                
                                vv.scaleX = scale / sX
                                vv.scaleY = scale / sY
                                vv.pivotX = viewWidth / 2f
                                vv.pivotY = viewHeight / 2f
                            }
                        }
                        vv.addOnLayoutChangeListener(layoutListener)
                        
                        mediaPlayer.start()
                    }
                }
                // Сохраняем listener в tag для доступа из onRelease
                vv.tag = { layoutListener }
                vv
            },
            update = {
                // Ничего — воспроизведение управляется через OnPreparedListener
            },
            onRelease = { videoView ->
                // Удаляем layout listener перед остановкой
                @Suppress("UNCHECKED_CAST")
                val getListener = videoView.tag as? () -> View.OnLayoutChangeListener?
                getListener?.invoke()?.let { videoView.removeOnLayoutChangeListener(it) }
                videoView.stopPlayback()
            }
        )
    }
}

