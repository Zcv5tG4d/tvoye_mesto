package com.example.regina_app.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import android.widget.Toast
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import com.example.regina_app.BuildConfig
import com.example.regina_app.domain.repository.LocalModelStatus
import com.example.regina_app.ui.theme.DefaultSc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val biometricLock by viewModel.biometricLock.collectAsStateWithLifecycle()
    val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val localModelStatus by viewModel.localModelStatus.collectAsStateWithLifecycle()
    val downloadWifiOnly by viewModel.downloadWifiOnly.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showClearDialog by remember { mutableStateOf(false) }
    var showNoInternetDialog by remember { mutableStateOf(false) }
    var showMobileDownloadConfirmDialog by remember { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let {
            scope.launch {
                val content = viewModel.getThoughtsForExport()
                withContext(Dispatchers.IO) {
                    saveFile(context, it, content)
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        viewModel.backupAllData(outputStream)
                    }
                    Toast.makeText(context, "Резервная копия создана!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Ошибка экспорта: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        viewModel.restoreAllData(inputStream)
                    }
                    Toast.makeText(context, "Данные восстановлены!", Toast.LENGTH_SHORT).show()
                    context.findActivity()?.recreate()
                } catch (e: Exception) {
                    Toast.makeText(context, "Ошибка импорта: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
    ) {
        Header()

        SectionTitle("ВНЕШНИЙ ВИД")
        SettingsItem(
            icon = Icons.Default.Palette,
            title = "Тёмная тема",
            subtitle = "Использовать глубокую палитру",
            trailing = {
                Switch(
                    checked = darkTheme,
                    onCheckedChange = { viewModel.setDarkTheme(it) }
                )
            }
        )
        SettingsItem(
            icon = Icons.Default.Lock,
            title = "Блокировка приложения",
            subtitle = "Защитить вход биометрией",
            trailing = {
                Switch(
                    checked = biometricLock,
                    onCheckedChange = { viewModel.setBiometricLock(it) }
                )
            }
        )

        SectionTitle("ДАННЫЕ")
        SettingsItem(
            icon = Icons.Default.FileDownload,
            title = "Экспорт мыслей",
            subtitle = "Сохранить в .txt файл",
            trailing = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFFBBAEEE)) },
            onClick = { createDocumentLauncher.launch("thoughts_export.txt") }
        )
        SettingsItem(
            icon = Icons.Default.FileDownload,
            title = "Резервная копия (Экспорт)",
            subtitle = "Экспортировать БД и образы в .zip",
            trailing = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFFBBAEEE)) },
            onClick = { backupLauncher.launch("regina_backup.zip") }
        )
        SettingsItem(
            icon = Icons.Default.Refresh,
            title = "Восстановить из копии (Импорт)",
            subtitle = "Импортировать данные из .zip файла",
            trailing = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFFBBAEEE)) },
            onClick = { restoreLauncher.launch("application/zip") }
        )
        SettingsItem(
            icon = Icons.Default.DeleteForever,
            title = "Очистить данные",
            subtitle = "Удалить все записи",
            trailing = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFFBBAEEE)) },
            onClick = { showClearDialog = true }
        )

        SectionTitle("ИСКУССТВЕННЫЙ ИНТЕЛЛЕКТ")
        NanoStatusSection(
            status = localModelStatus,
            downloadWifiOnly = downloadWifiOnly,
            onPrepare = {
                val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                val network = connectivityManager.activeNetwork
                val capabilities = connectivityManager.getNetworkCapabilities(network)
                val isOnline = capabilities != null && (
                        capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
                )
                val isWifi = capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true ||
                             capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) == true
                
                if (!isOnline) {
                    showNoInternetDialog = true
                } else if (downloadWifiOnly && !isWifi) {
                    showMobileDownloadConfirmDialog = true
                } else {
                    viewModel.prepareLocalModel()
                }
            }
        )
        SettingsItem(
            icon = Icons.Default.Wifi,
            title = "Скачивать только по Wi-Fi",
            subtitle = "Не использовать мобильный интернет для загрузки ИИ (~1 ГБ)",
            trailing = {
                Switch(
                    checked = downloadWifiOnly,
                    onCheckedChange = { viewModel.setDownloadWifiOnly(it) }
                )
            }
        )
        ApiKeySection(
            currentKey = geminiApiKey,
            status = apiKeyStatus,
            onSave = { viewModel.saveAndValidateApiKey(it) }
        )

        SectionTitle("О ПРИЛОЖЕНИИ")
        SettingsItem(
            icon = Icons.Default.Info,
            title = "Версия",
            subtitle = BuildConfig.VERSION_NAME,
            trailing = {}
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Очистить все данные?") },
            text = { Text("Это действие нельзя отменить. Все мысли и образы будут удалены.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllData()
                    showClearDialog = false
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showNoInternetDialog) {
        AlertDialog(
            onDismissRequest = { showNoInternetDialog = false },
            title = { Text("Нет подключения к интернету") },
            text = { Text("Для скачивания локального ИИ Gemini Nano (~1 ГБ) необходимо активное подключение к сети. Пожалуйста, подключитесь к интернету и попробуйте снова.") },
            confirmButton = {
                TextButton(onClick = { showNoInternetDialog = false }) {
                    Text("ОК")
                }
            }
        )
    }

    if (showMobileDownloadConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showMobileDownloadConfirmDialog = false },
            title = { Text("Скачивание по сотовой сети?") },
            text = { Text("Включена опция 'Скачивать только по Wi-Fi'. Загрузка локального ИИ требует скачивания около 1 ГБ данных. Вы хотите временно отключить ограничение и продолжить скачивание по мобильной сети?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setDownloadWifiOnly(false)
                    viewModel.prepareLocalModel()
                    showMobileDownloadConfirmDialog = false
                }) {
                    Text("Скачать по сотовой")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMobileDownloadConfirmDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
fun Header() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                }
            }
    ) {
        Text(
            text = "настройки ✦",
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 20.sp,
            fontFamily = DefaultSc,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontSize = 14.sp
            )
        }
        trailing()
    }
}

private fun saveFile(context: Context, uri: Uri, content: String) {
    try {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            outputStream.write(content.toByteArray())
        }
    } catch (_: Exception) {}
}

private fun Context.findActivity(): android.app.Activity? {
    var currentContext = this
    while (currentContext is android.content.ContextWrapper) {
        if (currentContext is android.app.Activity) {
            return currentContext
        }
        currentContext = currentContext.baseContext
    }
    return null
}

/**
 * Секция ввода личного Gemini API-ключа.
 * Содержит: поле ввода (скрытый/открытый текст), кнопку сохранить+проверить, статус-чип.
 */
@Composable
fun ApiKeySection(
    currentKey: String,
    status: ApiKeyStatus,
    onSave: (String) -> Unit
) {
    var keyInput by remember(currentKey) { mutableStateOf(currentKey) }
    var keyVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Поле ввода ключа
        OutlinedTextField(
            value = keyInput,
            onValueChange = { keyInput = it },
            label = { Text("Gemini API-ключ") },
            placeholder = { Text("AIzaSy...") },
            singleLine = true,
            visualTransformation = if (keyVisible) VisualTransformation.None
                                   else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        imageVector = if (keyVisible) Icons.Default.VisibilityOff
                                      else Icons.Default.Visibility,
                        contentDescription = if (keyVisible) "Скрыть ключ" else "Показать ключ",
                        tint = Color(0xFFBBAEEE)
                    )
                }
            },
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFB5A9EC),
                unfocusedBorderColor = Color(0xFF6B5FA0).copy(alpha = 0.6f),
                focusedLabelColor = Color(0xFFEFDFFF),
                unfocusedLabelColor = Color(0xFFBBAEEE).copy(alpha = 0.8f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Кнопка сохранить + статус-чип в одной строке
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { onSave(keyInput) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Сохранить и проверить")
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Статус-чип
            val (chipColor, chipIcon, chipText) = when (status) {
                ApiKeyStatus.VALID   -> Triple(Color(0xFF2E7D32), Icons.Default.Check, "Подключён")
                ApiKeyStatus.INVALID -> Triple(Color(0xFFC62828), Icons.Default.Close, "Неверный")
                ApiKeyStatus.EMPTY   -> Triple(Color(0xFF546E7A), Icons.Default.Close, "Не задан")
                ApiKeyStatus.UNKNOWN -> Triple(Color(0xFF37474F), Icons.Default.Key,   "Проверяю…")
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = chipColor.copy(alpha = 0.15f),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = chipIcon,
                        contentDescription = null,
                        tint = chipColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = chipText,
                        color = chipColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Получите бесплатный ключ на aistudio.google.com",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            fontSize = 11.sp
        )
    }
}

/**
 * Секция статуса локальной модели Gemini Nano.
 * Показывает цветной чип с текущим состоянием и кнопку ручного запуска,
 * если модель ещё не готова к работе.
 */
@Composable
fun NanoStatusSection(
    status: LocalModelStatus,
    downloadWifiOnly: Boolean,
    onPrepare: () -> Unit
) {
    val (chipColor, statusLabel, statusDesc) = when (status) {
        is LocalModelStatus.Idle         -> Triple(Color(0xFF546E7A), "Проверка...", "Определяется состояние модели")
        is LocalModelStatus.NotSupported -> Triple(Color(0xFF546E7A), "Недоступно", "Gemini Nano не поддерживается на этом устройстве. Используйте API-ключ ниже для онлайн ИИ")
        is LocalModelStatus.NotDownloaded -> {
            if (downloadWifiOnly) {
                Triple(Color(0xFFE65100), "Не скачана", "Модель будет загружена при подключении к Wi-Fi")
            } else {
                Triple(Color(0xFFE65100), "Не скачана", "Загрузка возможна по мобильной сети (~1 ГБ)")
            }
        }
        is LocalModelStatus.DownloadPending -> Triple(Color(0xFFF57F17), "В очереди", "Скачивание поставлено в очередь Google Play Services")
        is LocalModelStatus.Downloading  -> Triple(Color(0xFF1565C0), "Скачивание ${status.progressPercent}%", "Загрузка модели Gemini Nano (~1 ГБ)")
        is LocalModelStatus.Initializing -> Triple(Color(0xFF6A1B9A), "Инициализация...", "Модель загружается в оперативную память")
        is LocalModelStatus.Ready        -> Triple(Color(0xFF2E7D32), "Готова ✦", "Gemini Nano активна и работает локально")
        is LocalModelStatus.Failed       -> Triple(Color(0xFFC62828), "Ошибка", status.error)
    }

    val showPrepareButton = status is LocalModelStatus.Idle ||
        status is LocalModelStatus.NotDownloaded ||
        status is LocalModelStatus.Failed

    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Строка: иконка + описание + чип статуса
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Локальный ИИ (Gemini Nano)",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = statusDesc,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            // Цветной чип статуса
            Surface(
                shape = MaterialTheme.shapes.small,
                color = chipColor.copy(alpha = 0.15f)
            ) {
                Text(
                    text = statusLabel,
                    color = chipColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Кнопка ручной инициализации — только если модель не готова
        if (showPrepareButton) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onPrepare,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Запустить ИИ")
            }
        }

        // Прогресс-бар при скачивании
        if (status is LocalModelStatus.Downloading && status.progressPercent > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            androidx.compose.material3.LinearProgressIndicator(
                progress = { status.progressPercent / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1565C0)
            )
        } else if (status is LocalModelStatus.Initializing ||
                   (status is LocalModelStatus.Downloading && status.progressPercent == 0)) {
            Spacer(modifier = Modifier.height(6.dp))
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF6A1B9A)
            )
        }
    }
}
