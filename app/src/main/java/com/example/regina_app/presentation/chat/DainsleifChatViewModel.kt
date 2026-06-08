package com.example.regina_app.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.regina_app.domain.model.ChatMessage
import com.example.regina_app.domain.model.MessageAction
import com.example.regina_app.domain.repository.DainsleifRepository
import com.example.regina_app.domain.repository.LocalModelStatus
import com.example.regina_app.domain.usecase.AddThoughtUseCase
import com.example.regina_app.domain.usecase.AddMoodUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.example.regina_app.data.local.datastore.SettingsDataStore

@HiltViewModel
class DainsleifChatViewModel @Inject constructor(
    private val dainsleifRepository: DainsleifRepository,
    private val addThoughtUseCase: AddThoughtUseCase,
    private val addMoodUseCase: AddMoodUseCase,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    init {
        viewModelScope.launch {
            if (dainsleifRepository.isLocalAiEnabled()) {
                dainsleifRepository.prepareLocalModel()
            }
        }
    }

    val messages = dainsleifRepository.getLocalMessagesFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    /**
     * Одноразовое событие: эмитируется когда API-ключ отсутствует.
     * UI подписывается один раз и показывает Snackbar при открытии чата.
     */
    private val _apiKeyMissing = MutableSharedFlow<Unit>(replay = 0)
    val apiKeyMissing: SharedFlow<Unit> = _apiKeyMissing.asSharedFlow()

    /** Текущее состояние локальной модели Gemini Nano — прокси из репозитория. */
    val localModelStatus: StateFlow<LocalModelStatus> = dainsleifRepository.localModelStatus

    /**
     * Реактивный поток: true если пользователь ввёл свой API-ключ в настройках.
     * Автоматически обновляется при любом изменении ключа — без перезапуска чата.
     */
    val isApiKeyAvailable: StateFlow<Boolean> = dainsleifRepository.isUserApiKeySetFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    fun initialize(initialContext: String?, initialMood: String?) {
        viewModelScope.launch {
            val lastReactedContext = settingsDataStore.lastReactedContextFlow.first()
            val lastReactedMood = settingsDataStore.lastReactedMoodFlow.first()

            // Проверяем, нужно ли показать уведомление об отсутствии ключа
            if (!dainsleifRepository.isApiKeySet()) {
                _apiKeyMissing.emit(Unit)
            }
            val currentMessages = dainsleifRepository.getLocalMessagesFlow().first()
            if (currentMessages.isEmpty()) {
                if (!initialContext.isNullOrBlank() && initialContext != lastReactedContext) {
                    val cleanedContext = cleanDainsleifFrame(initialContext)
                    // Если зашли через мысль, добавляем реплику пользователя
                    val userMsg = ChatMessage(text = cleanedContext, isUser = true)
                    dainsleifRepository.saveLocalMessage(userMsg)
                    settingsDataStore.setLastReactedContext(initialContext)
                    getDainsleifResponse(listOf(userMsg))
                } else if (!initialMood.isNullOrBlank() && initialMood != lastReactedMood) {
                    // Если зашли с выбранным настроением
                    val systemGreeting = ChatMessage(
                        text = "Приветствую вас, миледи. Я чувствую, что сегодня в вашей душе царит настроение «$initialMood». Позвольте мне помочь вам разделить эти мгновения судьбы.",
                        isUser = false
                    )
                    dainsleifRepository.saveLocalMessage(systemGreeting)
                    settingsDataStore.setLastReactedMood(initialMood)
                } else {
                    // Обычное приветствие
                    val greeting = ChatMessage(
                        text = "Приветствую вас, моя госпожа. Я, Дайнслейф, буду вашим немым свидетелем и хранителем ветвей времени на вашем пути. О чем бы вы хотели поведать мне сегодня?",
                        isUser = false
                    )
                    dainsleifRepository.saveLocalMessage(greeting)
                }
            } else {
                // Если история не пуста, но передан новый контекст (например, перешли с главной по клику на "спросить")
                if (!initialContext.isNullOrBlank() && initialContext != lastReactedContext) {
                    val cleanedContext = cleanDainsleifFrame(initialContext)
                    val alreadyHasContext = currentMessages.any { msg ->
                        (msg.isUser && msg.text == cleanedContext) ||
                        (msg.suggestedAction is MessageAction.AddThought && 
                         msg.suggestedAction.text == initialContext)
                    }
                    if (!alreadyHasContext) {
                        val userMsg = ChatMessage(text = cleanedContext, isUser = true)
                        dainsleifRepository.saveLocalMessage(userMsg)
                        settingsDataStore.setLastReactedContext(initialContext)
                        val updatedList = currentMessages + userMsg
                        getDainsleifResponse(updatedList)
                    }
                } else if (!initialMood.isNullOrBlank() && initialMood != lastReactedMood) {
                    // Добавим приветствие по настроению, если его еще не было для этого конкретного настроения в истории
                    val latestGreetedMood = currentMessages.asReversed().firstNotNullOfOrNull { msg ->
                        if (!msg.isUser && (msg.text.contains("настроение") || msg.text.contains("переменилось"))) {
                            val startIndex = msg.text.indexOf("«")
                            val endIndex = msg.text.indexOf("»")
                            if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
                                msg.text.substring(startIndex + 1, endIndex)
                            } else {
                                null
                            }
                        } else {
                            null
                        }
                    }
                    if (latestGreetedMood != initialMood) {
                        val moodGreetingText = "Я чувствую, что сейчас ваше настроение переменилось на «$initialMood», миледи. О чем вы размышляете?"
                        val systemGreeting = ChatMessage(
                            text = moodGreetingText,
                            isUser = false
                        )
                        dainsleifRepository.saveLocalMessage(systemGreeting)
                        settingsDataStore.setLastReactedMood(initialMood)
                    }
                }
            }
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        
        viewModelScope.launch {
            val userMsg = ChatMessage(text = text, isUser = true)
            dainsleifRepository.saveLocalMessage(userMsg)
            
            // Получаем актуальный список сообщений напрямую из БД, чтобы не потерять контекст диалога
            val currentMessages = dainsleifRepository.getLocalMessagesFlow().first()
            val alreadyHasThisMsg = currentMessages.any { it.id == userMsg.id }
            val updatedList = if (alreadyHasThisMsg) currentMessages else currentMessages + userMsg
            
            getDainsleifResponse(updatedList)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            dainsleifRepository.clearChatHistory()
            initialize(null, null)
        }
    }

    private suspend fun getDainsleifResponse(history: List<ChatMessage>) {
        _isLoading.value = true
        
        dainsleifRepository.getChatResponse(history)
            .catch { _ ->
                _isLoading.value = false
                val errorMsg = ChatMessage(
                    text = "Дайнслейф сейчас безмолвствует... Хранитель ветвей утерял нити судьбы. Попробуйте написать позже.",
                    isUser = false
                )
                dainsleifRepository.saveLocalMessage(errorMsg)
            }
            .collect { rawReply ->
                _isLoading.value = false
                
                // Парсим скрытые действия
                val (cleanedReply, action) = parseResponse(rawReply)
                
                // Проверяем, просил ли пользователь выполнить действие явно
                val lastUserMsg = history.lastOrNull { it.isUser }?.text?.lowercase() ?: ""
                val isExplicitRequest = lastUserMsg.contains("запиши") || 
                                        lastUserMsg.contains("сохрани") || 
                                        lastUserMsg.contains("поставь") || 
                                        lastUserMsg.contains("установи") ||
                                        lastUserMsg.contains("добавь")

                val dainsleifMsg = ChatMessage(
                    text = cleanedReply,
                    isUser = false,
                    suggestedAction = action,
                    isActionExecuted = false
                )
                
                dainsleifRepository.saveLocalMessage(dainsleifMsg)
                
                // Если это был явный запрос — выполняем действие автоматически!
                if (isExplicitRequest && action != null) {
                    executeAction(dainsleifMsg.id, action)
                }
            }
    }

    fun executeAction(messageId: String, action: MessageAction) {
        viewModelScope.launch {
            try {
                when (action) {
                    is MessageAction.AddThought -> {
                        addThoughtUseCase(action.text)
                    }
                    is MessageAction.SetMood -> {
                        val index = when (action.mood.lowercase().trim()) {
                            "агония" -> 1
                            "уныние", "темно" -> 2
                            "грусть" -> 3
                            "пустота" -> 4
                            "туман" -> 5
                            "спокойно", "тихо" -> 6
                            "тепло" -> 7
                            "радость" -> 8
                            "восторг", "остро" -> 9
                            "эйфория" -> 10
                            else -> {
                                action.mood.trim().toIntOrNull()?.coerceIn(1, 10) ?: 6
                            }
                        }
                        addMoodUseCase(index)
                    }
                }
                
                // Обновляем статус сообщения, помечая действие как выполненное
                dainsleifRepository.markActionExecuted(messageId)
            } catch (_: Exception) {
                // Если не получилось, оставляем статус невыполненным
            }
        }
    }

    private fun parseResponse(rawText: String): Pair<String, MessageAction?> {
        val thoughtMatch = THOUGHT_REGEX.find(rawText)
        if (thoughtMatch != null) {
            val textToSave = thoughtMatch.groupValues[1]
            val cleanedText = rawText.replace(THOUGHT_REGEX, "").trim()
            return Pair(cleanedText, MessageAction.AddThought(textToSave))
        }

        val moodMatch = MOOD_REGEX.find(rawText)
        if (moodMatch != null) {
            val moodValue = moodMatch.groupValues[1]
            val cleanedText = rawText.replace(MOOD_REGEX, "").trim()
            return Pair(cleanedText, MessageAction.SetMood(moodValue))
        }

        return Pair(rawText, null)
    }

    private fun cleanDainsleifFrame(text: String): String {
        val startIndex = text.indexOf("«")
        val endIndex = text.lastIndexOf("»")
        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            val inner = text.substring(startIndex + 1, endIndex).trim()
            if (inner.isNotBlank()) return inner
        }
        
        val firstQuote = text.indexOf("\"")
        val lastQuote = text.lastIndexOf("\"")
        if (firstQuote != -1 && lastQuote != -1 && lastQuote > firstQuote) {
            val inner = text.substring(firstQuote + 1, lastQuote).trim()
            if (inner.isNotBlank()) return inner
        }
        return text
    }

    companion object {
        private val THOUGHT_REGEX = """\[ACTION:ADD_THOUGHT text="([^"]+)"]""".toRegex()
        private val MOOD_REGEX = """\[ACTION:SET_MOOD mood="([^"]+)"]""".toRegex()
    }
}
