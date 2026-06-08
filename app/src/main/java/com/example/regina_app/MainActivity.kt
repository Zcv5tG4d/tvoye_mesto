package com.example.regina_app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.regina_app.presentation.navigation.AppNavGraph
import com.example.regina_app.presentation.navigation.BottomNavBar
import com.example.regina_app.presentation.settings.SettingsViewModel
import com.example.regina_app.ui.theme.Regina_appTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.regina_app.presentation.splash.SplashScreen

import androidx.fragment.app.FragmentActivity
import com.example.regina_app.presentation.auth.BiometricLockScreen

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ru-RU"))
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val isDarkTheme by settingsViewModel.darkTheme.collectAsStateWithLifecycle()
            
            Regina_appTheme(darkTheme = isDarkTheme) {
                var showSplash by remember { mutableStateOf(true) }
                var isAuthenticated by remember { mutableStateOf(false) }
                val isBiometricLockEnabled by settingsViewModel.biometricLock.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    // MainScreen ВСЕГДА компонуется в фоне — и под сплэшем, и под биометрией.
                    // Это гарантирует что все ViewModel, Room-запросы и анимации инициализируются
                    // заблаговременно. После снятия любого оверлея главный экран уже полностью готов.
                    MainScreen()

                    // Экран биометрии лежит поверх главного экрана.
                    // Показывается только после скрытия сплэша, чтобы не перебивать видео.
                    // Убирается сразу после успешной аутентификации — MainScreen уже готов под ним.
                    if (isBiometricLockEnabled && !isAuthenticated && !showSplash) {
                        BiometricLockScreen(
                            onSuccess = { isAuthenticated = true }
                        )
                    }

                    // Сплэш лежит поверх всего и просто исчезает — без тяжёлой двойной компоновки.
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = EnterTransition.None,
                        exit = fadeOut(animationSpec = tween(300))
                    ) {
                        SplashScreen(
                            onDismiss = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    AppNavGraph(navController = navController)
}
