package com.example.regina_app.domain.repository

import com.example.regina_app.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Состояния локальной модели Gemini Nano / AICore.
 * Используется в UI для отображения актуального статуса.
 */
sealed class LocalModelStatus {
    /** Статус ещё не определён (сразу после запуска). */
    object Idle : LocalModelStatus()
    /** Устройство не поддерживает AICore / Gemini Nano. */
    object NotSupported : LocalModelStatus()
    /** Модель не скачана — ожидается фоновое скачивание системой. */
    object NotDownloaded : LocalModelStatus()
    /** Скачивание начато; [totalBytes] = ожидаемый размер (0 если неизвестен). */
    data class Downloading(val progressPercent: Int, val totalBytes: Long = 0L) : LocalModelStatus()
    /** Скачивание поставлено в очередь системой. */
    object DownloadPending : LocalModelStatus()
    /** Модель загружается из флеш-памяти в ОЗУ (холодный старт). */
    object Initializing : LocalModelStatus()
    /** Модель готова к инференсу. */
    object Ready : LocalModelStatus()
    /** Критическая ошибка. */
    data class Failed(val error: String) : LocalModelStatus()
}

interface DainsleifRepository {
    fun getResponse(thoughtText: String, mood: String?): Flow<String>
    fun getChatResponse(history: List<ChatMessage>): Flow<String>
    fun getLocalMessagesFlow(): Flow<List<ChatMessage>>
    suspend fun saveLocalMessage(message: ChatMessage)
    suspend fun markActionExecuted(id: String)
    suspend fun clearChatHistory()
    /** Возвращает true если задан хотя бы один рабочий API-ключ (пользовательский или встроенный). */
    suspend fun isApiKeySet(): Boolean

    /**
     * Возвращает true только если пользователь сам ввёл свой API-ключ в настройках.
     * Встроенный BuildConfig-ключ игнорируется.
     */
    suspend fun isUserApiKeySet(): Boolean

    /**
     * Реактивный поток: эмитирует true как только пользователь сохранил свой API-ключ,
     * и false когда ключ удалён. Позволяет UI мгновенно обновить статус без перезапуска чата.
     */
    fun isUserApiKeySetFlow(): Flow<Boolean>

    /** Текущее состояние локальной AI-модели Gemini Nano. */
    val localModelStatus: StateFlow<LocalModelStatus>

    suspend fun isLocalAiEnabled(): Boolean
    suspend fun setLocalAiEnabled(enabled: Boolean)

    suspend fun isDownloadWifiOnly(): Boolean
    suspend fun setDownloadWifiOnly(enabled: Boolean)
    fun isDownloadWifiOnlyFlow(): Flow<Boolean>

    /**
     * Подготавливает (прогревает) движок Gemini Nano.
     * Вызывать при открытии чата, чтобы убрать задержку «холодного старта».
     * Автоматически обновляет [localModelStatus].
     */
    suspend fun prepareLocalModel()
}
