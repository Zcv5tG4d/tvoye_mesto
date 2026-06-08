package com.example.regina_app.presentation.auth

import android.widget.Toast
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.regina_app.ui.theme.DefaultSc

@Composable
fun BiometricLockScreen(
    onSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    val executor = ContextCompat.getMainExecutor(context)
    val biometricPrompt = activity?.let { act ->
        BiometricPrompt(act, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED && 
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_NO_BIOMETRICS
                ) {
                    Toast.makeText(context, errString, Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    val authenticators = BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Вход в личное пространство")
        .setSubtitle("Подтвердите личность для входа в приложение")
        .setAllowedAuthenticators(authenticators)
        .build()

    fun triggerAuth() {
        val biometricManager = BiometricManager.from(context)
        val canAuth = biometricManager.canAuthenticate(authenticators)
        
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            // Если биометрия/пароль не настроены на устройстве, пропускаем во избежание блокировки
            onSuccess()
            return
        }

        try {
            biometricPrompt?.authenticate(promptInfo)
        } catch (e: Exception) {
            e.printStackTrace()
            // Резервный пропуск при программной ошибке
            onSuccess()
        }
    }

    LaunchedEffect(Unit) {
        triggerAuth()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D0A1B),
                        Color(0xFF191433)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Fingerprint,
                contentDescription = "Биометрия",
                tint = Color(0xFF8C76EC),
                modifier = Modifier.size(96.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "личное пространство",
                fontFamily = DefaultSc,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color(0xFFECE6FF),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Приложение защищено биометрической аутентификацией",
                fontFamily = DefaultSc,
                fontSize = 14.sp,
                color = Color(0xFF9E8FFF),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = { triggerAuth() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF8C76EC),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Авторизоваться",
                    fontFamily = DefaultSc,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
