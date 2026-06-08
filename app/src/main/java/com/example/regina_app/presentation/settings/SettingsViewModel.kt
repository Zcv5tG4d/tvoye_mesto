package com.example.regina_app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import com.example.regina_app.data.local.database.AppDatabase
import com.example.regina_app.data.local.datastore.SettingsDataStore
import com.example.regina_app.domain.model.Thought
import com.example.regina_app.domain.repository.CollectionRepository
import com.example.regina_app.domain.repository.DainsleifRepository
import com.example.regina_app.domain.repository.LocalModelStatus
import com.example.regina_app.domain.repository.MoodRepository
import com.example.regina_app.domain.repository.ThoughtRepository
import com.example.regina_app.util.ImageStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.InputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

enum class ApiKeyStatus { UNKNOWN, VALID, INVALID, EMPTY }

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val thoughtRepository: ThoughtRepository,
    private val collectionRepository: CollectionRepository,
    private val moodRepository: MoodRepository,
    private val imageStorage: ImageStorage,
    private val db: AppDatabase,
    private val dainsleifRepository: DainsleifRepository,
    @ApplicationContext context: Context
) : ViewModel() {

    private val context = context

    val darkTheme: StateFlow<Boolean> = settingsDataStore.darkThemeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = true
        )

    val biometricLock: StateFlow<Boolean> = settingsDataStore.biometricLockFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    /** Личный Gemini API-ключ, сохранённый пользователем. */
    val geminiApiKey: StateFlow<String> = settingsDataStore.geminiApiKeyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ""
        )

    private val _apiKeyStatus = MutableStateFlow(ApiKeyStatus.UNKNOWN)
    /** Статус последней проверки API-ключа. */
    val apiKeyStatus: StateFlow<ApiKeyStatus> = _apiKeyStatus.asStateFlow()

    /** Текущее состояние локальной модели Gemini Nano — прокси из репозитория. */
    val localModelStatus: StateFlow<LocalModelStatus> = dainsleifRepository.localModelStatus

    val downloadWifiOnly: StateFlow<Boolean> = dainsleifRepository.isDownloadWifiOnlyFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = true
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val savedKey = settingsDataStore.geminiApiKeyFlow.first()
            _apiKeyStatus.value = if (savedKey.isBlank()) {
                ApiKeyStatus.EMPTY
            } else {
                ApiKeyStatus.VALID
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setDarkTheme(enabled) }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setBiometricLock(enabled) }
    }

    fun setDownloadWifiOnly(enabled: Boolean) {
        viewModelScope.launch { dainsleifRepository.setDownloadWifiOnly(enabled) }
    }

    /** Запускает подготовку (прогрев) Gemini Nano вручную из екрана настроек. */
    fun prepareLocalModel() {
        viewModelScope.launch {
            dainsleifRepository.setLocalAiEnabled(true)
            dainsleifRepository.prepareLocalModel()
        }
    }

    /**
     * Сохраняет ключ и сразу запускает его проверку через реальный API-запрос.
     * Обновляет [apiKeyStatus] по результату.
     */
    fun saveAndValidateApiKey(key: String) {
        viewModelScope.launch {
            val trimmed = key.trim()
            settingsDataStore.setGeminiApiKey(trimmed)
            if (trimmed.isBlank()) {
                _apiKeyStatus.value = ApiKeyStatus.EMPTY
                return@launch
            }
            _apiKeyStatus.value = ApiKeyStatus.UNKNOWN // показываем прогресс
            val valid = withContext(Dispatchers.IO) { pingGeminiApi(trimmed) }
            _apiKeyStatus.value = if (valid) ApiKeyStatus.VALID else ApiKeyStatus.INVALID
        }
    }

    /** Проверяет ключ минимальным запросом и возвращает true если API ответило 200. */
    private fun pingGeminiApi(key: String): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"
            val url = URL("$endpoint?key=$key")
            conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json; utf-8")
            conn.setRequestProperty("Accept", "application/json")
            conn.doOutput = true
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            val body = """{"contents":[{"parts":[{"text":"hi"}]}]}"""
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val code = conn.responseCode
            android.util.Log.i("SettingsVM", "pingGeminiApi response code = $code")
            if (code != HttpURLConnection.HTTP_OK) {
                val errorBody = try {
                    conn.errorStream?.bufferedReader()?.readText() ?: "(no error stream)"
                } catch (e: Exception) {
                    "(unreadable error stream: ${e.message})"
                }
                android.util.Log.e("SettingsVM", "pingGeminiApi failed: $errorBody")
            }
            code == HttpURLConnection.HTTP_OK
        } catch (e: Exception) {
            android.util.Log.e("SettingsVM", "pingGeminiApi exception occurred", e)
            false
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun getThoughtsForExport(): String = withContext(Dispatchers.IO) {
        val thoughts = thoughtRepository.getAllThoughts().first()
        thoughts.joinToString("\n\n") { thought ->
            "${formatTimestamp(thought.createdAt)}\n${thought.text}"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            thoughtRepository.deleteAllThoughts()
            collectionRepository.deleteAllItems()
            moodRepository.deleteAllMoods()
            imageStorage.clearAllImages()
        }
    }

    suspend fun backupAllData(outputStream: OutputStream) = withContext(Dispatchers.IO) {
        // Force WAL checkpoint to ensure all data is flushed from WAL to DB
        try {
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        ZipOutputStream(outputStream.buffered()).use { zos ->
            // 1. Pack database files
            val dbFile = context.getDatabasePath("regina_database")
            val dbDir = dbFile.parentFile
            if (dbDir != null && dbDir.exists()) {
                val dbFiles = dbDir.listFiles() ?: emptyArray()
                for (file in dbFiles) {
                    if (file.name.startsWith("regina_database")) {
                        addFileToZip(zos, file, "database/${file.name}")
                    }
                }
            }

            // 2. Pack local images
            val imagesDir = File(context.filesDir, "images")
            if (imagesDir.exists()) {
                val imageFiles = imagesDir.listFiles() ?: emptyArray()
                for (file in imageFiles) {
                    addFileToZip(zos, file, "images/${file.name}")
                }
            }
        }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, zipPath: String) {
        if (!file.exists()) return
        val entry = ZipEntry(zipPath)
        zos.putNextEntry(entry)
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (fis.read(buffer).also { bytesRead = it } != -1) {
                zos.write(buffer, 0, bytesRead)
            }
        }
        zos.closeEntry()
    }

    suspend fun restoreAllData(inputStream: InputStream) = withContext(Dispatchers.IO) {
        // 1. Close database connection
        try {
            db.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Clear current database files
        val dbFile = context.getDatabasePath("regina_database")
        val dbDir = dbFile.parentFile
        if (dbDir != null && dbDir.exists()) {
            dbDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("regina_database")) {
                    file.delete()
                }
            }
        }

        // 3. Clear current images
        val imagesDir = File(context.filesDir, "images")
        if (imagesDir.exists()) {
            imagesDir.listFiles()?.forEach { it.delete() }
        } else {
            imagesDir.mkdirs()
        }

        // 4. Extract ZIP entries using 8KB buffering
        ZipInputStream(inputStream.buffered()).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            val buffer = ByteArray(8192)
            while (entry != null) {
                val path = entry.name
                if (path.startsWith("database/")) {
                    val fileName = path.removePrefix("database/")
                    val targetFile = File(dbDir, fileName)
                    
                    // Secure path validation against Zip Slip
                    if (dbDir == null || !targetFile.canonicalPath.startsWith(dbDir.canonicalPath)) {
                        throw SecurityException("Обнаружена попытка выхода за пределы директории в ZIP архиве (Zip Slip)!")
                    }
                    
                    targetFile.parentFile?.mkdirs()
                    targetFile.outputStream().use { fos ->
                        var len: Int
                        while (zis.read(buffer).also { len = it } != -1) {
                            fos.write(buffer, 0, len)
                        }
                    }
                } else if (path.startsWith("images/")) {
                    val fileName = path.removePrefix("images/")
                    val targetFile = File(imagesDir, fileName)
                    
                    // Secure path validation against Zip Slip
                    if (!targetFile.canonicalPath.startsWith(imagesDir.canonicalPath)) {
                        throw SecurityException("Обнаружена попытка выхода за пределы директории в ZIP архиве (Zip Slip)!")
                    }
                    
                    targetFile.parentFile?.mkdirs()
                    targetFile.outputStream().use { fos ->
                        var len: Int
                        while (zis.read(buffer).also { len = it } != -1) {
                            fos.write(buffer, 0, len)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    companion object {
        private val exportFormatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", java.util.Locale.getDefault())
    }

    private fun formatTimestamp(timestamp: Long): String {
        return java.time.Instant.ofEpochMilli(timestamp)
            .atZone(java.time.ZoneId.systemDefault())
            .format(exportFormatter)
    }
}

