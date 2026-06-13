package com.example.regina_app.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.regina_app.domain.model.ChatMessage
import com.example.regina_app.domain.repository.DainsleifRepository
import com.example.regina_app.domain.repository.LocalModelStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import com.example.regina_app.data.local.dao.ChatMessageDao
import com.example.regina_app.data.local.entity.ChatMessageEntity
import com.example.regina_app.data.mapper.*
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import java.nio.charset.StandardCharsets
import com.google.ai.edge.aicore.DownloadCallback
import com.google.ai.edge.aicore.DownloadConfig
import com.google.ai.edge.aicore.GenerativeAIException
import com.google.ai.edge.aicore.GenerativeModel
import com.google.ai.edge.aicore.generationConfig
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.firstOrNull
import com.example.regina_app.data.local.datastore.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Singleton
class DainsleifRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val chatMessageDao: ChatMessageDao,
    private val settingsDataStore: SettingsDataStore
) : DainsleifRepository {

    private val context = context
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Кэшируем ConnectivityManager — не вызываем getSystemService на каждый запрос
    private val connectivityManager by lazy {
        this.context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }

    // ── LocalModelStatus ──────────────────────────────────────────────────────

    private val _localModelStatus = MutableStateFlow<LocalModelStatus>(LocalModelStatus.Idle)
    override val localModelStatus: StateFlow<LocalModelStatus> = _localModelStatus.asStateFlow()

    private fun isNotSupportedError(msg: String?): Boolean {
        if (msg == null) return false
        return msg.contains("not supported", ignoreCase = true) ||
               msg.contains("not available", ignoreCase = true) ||
               msg.contains("NOT_AVAILABLE", ignoreCase = false) ||
               msg.contains("Required LLM feature", ignoreCase = true) ||
               msg.contains("INFERENCE_ERROR", ignoreCase = true) ||
               msg.contains("error code 8", ignoreCase = true)
    }

    /**
     * DownloadCallback получает события от системы AICore о скачивании модели Gemini Nano.
     * Переводит _localModelStatus в соответствующее состояние, которое транслируется в UI.
     */
    private val nanoDownloadCallback = object : DownloadCallback {
        override fun onDownloadStarted(bytesToDownload: Long) {
            android.util.Log.i("DainsleifRepo", "Gemini Nano download started, total=${bytesToDownload} bytes")
            _localModelStatus.value = LocalModelStatus.Downloading(progressPercent = 0, totalBytes = bytesToDownload)
        }

        override fun onDownloadProgress(totalBytesDownloaded: Long) {
            val current = _localModelStatus.value
            val total = if (current is LocalModelStatus.Downloading) current.totalBytes else 0L
            val percent = if (total > 0) ((totalBytesDownloaded * 100) / total).toInt().coerceIn(0, 99) else 0
            android.util.Log.d("DainsleifRepo", "Gemini Nano download progress: $totalBytesDownloaded / $total bytes ($percent%)")
            _localModelStatus.value = LocalModelStatus.Downloading(progressPercent = percent, totalBytes = total)
        }

        override fun onDownloadCompleted() {
            android.util.Log.i("DainsleifRepo", "Gemini Nano download completed")
            // После скачивания ставим Initializing и запускаем подготовку модели
            _localModelStatus.value = LocalModelStatus.Initializing
            repositoryScope.launch {
                settingsDataStore.setLocalModelDownloaded(true)
                prepareLocalModel()
            }
        }

        override fun onDownloadPending() {
            android.util.Log.i("DainsleifRepo", "Gemini Nano download pending")
            _localModelStatus.value = LocalModelStatus.DownloadPending
        }

        override fun onDownloadFailed(failureStatus: String, e: GenerativeAIException) {
            android.util.Log.e("DainsleifRepo", "Gemini Nano download failed [$failureStatus]: ${e.message}")
            _localModelStatus.value = if (isNotSupportedError(e.message)) {
                LocalModelStatus.NotSupported
            } else {
                LocalModelStatus.Failed("Ошибка загрузки [$failureStatus]: ${e.localizedMessage ?: e.message}")
            }
        }

        override fun onDownloadDidNotStart(e: GenerativeAIException) {
            android.util.Log.w("DainsleifRepo", "Gemini Nano download did not start: ${e.message}")
            _localModelStatus.value = if (isNotSupportedError(e.message)) {
                LocalModelStatus.NotSupported
            } else {
                LocalModelStatus.Failed("Загрузка не началась: ${e.localizedMessage ?: e.message}")
            }
        }
    }

    private var localGenerativeModel: GenerativeModel? = null

    /**
     * Lazy-singleton Gemini Nano модель.
     * topK — обязательный параметр для Gemini Nano: без него модель
     * может вернуть пустой результат или выбросить исключение.
     * При пересоздании старая модель закрывается (освобождает AICore-ресурсы).
     * DownloadConfig с nanoDownloadCallback позволяет системе AICore уведомлять нас
     * о ходе скачивания модели при первом запуске на устройстве.
     */
    private fun getLocalModel(): GenerativeModel {
        val current = localGenerativeModel
        if (current != null) return current
        return synchronized(this) {
            val existing = localGenerativeModel
            if (existing != null) {
                existing
            } else {
                val model = GenerativeModel(
                    generationConfig = generationConfig {
                        context = this@DainsleifRepositoryImpl.context.applicationContext
                        temperature = 0.8f
                        topK = 40          // Обязателен для Gemini Nano
                        maxOutputTokens = 256
                    },
                    downloadConfig = DownloadConfig(downloadCallback = nanoDownloadCallback)
                )
                localGenerativeModel = model
                android.util.Log.i("DainsleifRepo", "GenerativeModel (Gemini Nano) instance created with DownloadCallback")
                model
            }
        }
    }

    /**
     * Прогревает движок Gemini Nano заранее (перед первым инференсом).
     * Переводит статус в [LocalModelStatus.Initializing], затем в [LocalModelStatus.Ready].
     * Если устройство не поддерживает AICore — устанавливает [LocalModelStatus.NotSupported].
     */
    override suspend fun prepareLocalModel() = withContext(Dispatchers.IO) {
        // Не прогревать повторно если уже Ready или идёт скачивание
        val current = _localModelStatus.value
        if (current is LocalModelStatus.Ready ||
            current is LocalModelStatus.Downloading ||
            current is LocalModelStatus.DownloadPending) return@withContext

        // Проверяем статус скачивания
        val downloaded = settingsDataStore.localModelDownloadedFlow.firstOrNull() ?: false
        val wifiOnly = settingsDataStore.downloadWifiOnlyFlow.firstOrNull() ?: true

        // Если интернета вообще нет и модель еще не скачана — переводим в статус ошибки сразу
        if (!downloaded && !isOnline()) {
            android.util.Log.w("DainsleifRepo", "Model preparation aborted: no internet connection.")
            _localModelStatus.value = LocalModelStatus.Failed("Отсутствует интернет для загрузки ИИ")
            return@withContext
        }

        if (!downloaded && wifiOnly && !isWifiConnected()) {
            android.util.Log.i("DainsleifRepo", "Model preparation deferred: downloadWifiOnly is enabled, but Wi-Fi is not connected.")
            _localModelStatus.value = LocalModelStatus.NotDownloaded
            return@withContext
        }

        _localModelStatus.value = LocalModelStatus.Initializing
        try {
            val model = getLocalModel()
            model.prepareInferenceEngine()
            // Если подготовка удалась — модель точно на устройстве!
            settingsDataStore.setLocalModelDownloaded(true)
            _localModelStatus.value = LocalModelStatus.Ready
            android.util.Log.i("DainsleifRepo", "Gemini Nano prepareInferenceEngine() OK — model Ready")
        } catch (e: Exception) {
            android.util.Log.w("DainsleifRepo", "prepareInferenceEngine failed [${e.javaClass.simpleName}]: ${e.message}")
            // Если статус уже Downloading/Pending (установлен коллбэком) — не перетираем
            val afterError = _localModelStatus.value
            if (afterError !is LocalModelStatus.Downloading && afterError !is LocalModelStatus.DownloadPending) {
                // Различаем: модель не скачана vs. устройство не поддерживает
                _localModelStatus.value = if (isNotSupportedError(e.message)) {
                    LocalModelStatus.NotSupported
                } else {
                    LocalModelStatus.Failed("Не удалось запустить: ${e.localizedMessage ?: e.message ?: "неизвестный сбой"}")
                }
            }
        }
    }


    // Максимальный размер ответа (1 MB) для защиты от OOM
    private val MAX_RESPONSE_SIZE = 1_048_576

    // Gemini API — ключ загружается из local.properties через BuildConfig
    private val apiEndpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"
    private val apiKey = com.example.regina_app.BuildConfig.GEMINI_API_KEY

    private val offlineQuotes = listOf(
        "Судьба — это лишь узор, который мы ткем своими шагами. Ваша грусть сейчас, миледи, — лишь тень проходящего облака.",
        "Не торопитесь разгадать все тайны этого мира за один день, миледи. Дайте своему сердцу отдохнуть в тишине.",
        "В самые темные времена звезды светят ярче всего. Помните, миледи, что даже Бездна имеет свой конец.",
        "Прошлое уже предрешено, а будущее скрыто в тумане. Но ваш выбор здесь и сейчас, моя госпожа, — это единственное, что имеет значение.",
        "Я видел падение великих царств, но даже их руины со временем зарастали прекрасными цветами. Ваши тревоги тоже утихнут, госпожа.",
        "Слушайте тишину внутри себя, моя госпожа. В ней часто скрываются самые важные ответы, которые вы ищете.",
        "Вы проделали долгий и благородный путь, миледи. Позвольте себе передышку. Даже хранителям ветвей нужен привал.",
        "Каждая рана оставляет шрам, моя госпожа, но эти шрамы — лишь доказательство того, что вы были сильнее любых обстоятельств.",
        "Не бойтесь темноты, миледи, ведь только в ней рождается истинный свет. Я буду вашим верным свидетелем в этом путешествии.",
        "Ваша душа сейчас похожа на тихое озеро, госпожа. Дайте кругам на воде успокоиться, и вы увидите чистое отражение неба."
    )

    private val sadnessKeywords = listOf(
        "груст", "один", "тоск", "печал", "слез", "боль", "плохо", "тяжел",
        "sad", "anxiet", "anxious", "depress", "lonel", "cry", "hurt", "fear", "scared", "worried"
    )
    private val tiredKeywords = listOf(
        "устал", "силы", "выгор", "спать", "сложн", "трудно", "надоел",
        "tired", "exhaust", "sleep", "burnout", "hard", "weary"
    )
    private val joyKeywords = listOf(
        "хорош", "рад", "счастл", "улыб", "тепло", "люб", "класс", "супер",
        "happy", "joy", "good", "love", "great", "wonder", "fine", "cool"
    )

    /**
     * Определяет активный API-ключ: приоритет — личный ключ из DataStore,
     * затем ключ из BuildConfig (ключ разработчика).
     * Возвращает null если оба пусты — сетевой вызов будет пропущен.
     */
    private suspend fun resolveApiKey(): String? {
        val userKey = settingsDataStore.geminiApiKeyFlow.firstOrNull()?.trim()
        if (!userKey.isNullOrBlank()) return userKey
        val buildKey = apiKey.trim()
        if (buildKey.isNotBlank()) return buildKey
        return null
    }

    /** Возвращает true, если хотя бы один ключ задан и непуст (любой: пользовательский или встроенный). */
    override suspend fun isApiKeySet(): Boolean = resolveApiKey() != null

    /**
     * Возвращает true только если пользователь сам ввёл свой API-ключ в настройках.
     * Встроенный BuildConfig-ключ разработчика игнорируется.
     * Используется в UI для показа статуса «Онлайн ИИ активен».
     */
    override suspend fun isUserApiKeySet(): Boolean {
        val userKey = settingsDataStore.geminiApiKeyFlow.firstOrNull()?.trim()
        return !userKey.isNullOrBlank()
    }

    override fun isUserApiKeySetFlow(): kotlinx.coroutines.flow.Flow<Boolean> =
        settingsDataStore.geminiApiKeyFlow.map { key -> 
            key.trim().isNotBlank()
        }

    override suspend fun isLocalAiEnabled(): Boolean {
        return settingsDataStore.localAiEnabledFlow.firstOrNull() ?: false
    }

    override suspend fun setLocalAiEnabled(enabled: Boolean) {
        settingsDataStore.setLocalAiEnabled(enabled)
    }

    override suspend fun isDownloadWifiOnly(): Boolean {
        return settingsDataStore.downloadWifiOnlyFlow.firstOrNull() ?: true
    }

    override suspend fun setDownloadWifiOnly(enabled: Boolean) {
        settingsDataStore.setDownloadWifiOnly(enabled)
    }

    override fun isDownloadWifiOnlyFlow(): Flow<Boolean> {
        return settingsDataStore.downloadWifiOnlyFlow
    }

    private suspend fun generateOnDevice(prompt: String): String? = withContext(Dispatchers.IO) {
        if (_localModelStatus.value !is LocalModelStatus.Ready) {
            android.util.Log.i("DainsleifRepo", "On-device inference skipped: local model not Ready (status=${_localModelStatus.value})")
            return@withContext null
        }
        return@withContext try {
            val model = getLocalModel()
            val response = kotlinx.coroutines.withTimeoutOrNull(30000) {
                model.generateContent(prompt)
            }
            val text = response?.text?.trim()
            if (text.isNullOrBlank()) {
                android.util.Log.w("DainsleifRepo", "Gemini Nano returned empty response or timed out")
                null
            } else {
                android.util.Log.i("DainsleifRepo", "Gemini Nano inference OK, length=${text.length}")
                text
            }
        } catch (e: Exception) {
            android.util.Log.w(
                "DainsleifRepo",
                "Gemini Nano inference failed [${e.javaClass.simpleName}]: ${e.message}"
            )
            null
        }
    }

    // ── Вспомогательные HTTP-функции ─────────────────────────────────────────

    /**
     * Единая точка вызова Gemini REST API.
     *
     * [systemPrompt] передаётся через поле `systemInstruction` (НЕ через contents),
     * что соответствует официальной спецификации API v1beta.
     * Ранее системный промпт склеивался с первым сообщением — это нарушало
     * форматирование и приводило к непредсказуемым ответам модели.
     *
     * При HTTP-ошибке читается `errorStream` (при ошибках `inputStream` пуст),
     * тело ошибки логируется — теперь видны детали 400/401/403/429.
     *
     * Возвращает текст ответа или null при любой ошибке.
     */
    private suspend fun callGeminiApi(
        systemPrompt: String,
        contents: JSONArray
    ): String? = withContext(Dispatchers.IO) {
        // Если ни пользовательский ключ, ни BuildConfig-ключ не заданы — сразу null
        val activeKey = resolveApiKey() ?: run {
            android.util.Log.w("DainsleifRepo", "Gemini API skipped: no API key configured")
            return@withContext null
        }
        return@withContext try {
            val url = URL("$apiEndpoint?key=$activeKey")
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json; utf-8")
                connection.setRequestProperty("Accept", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000

                val requestJson = JSONObject().apply {
                    // Правильный способ передачи системного промпта в Gemini API v1beta
                    put("systemInstruction", JSONObject().apply {
                        put("parts", JSONArray().put(
                            JSONObject().apply { put("text", systemPrompt) }
                        ))
                    })
                    put("contents", contents)
                    put("generationConfig", JSONObject().apply {
                        put("temperature", 0.9)
                        put("maxOutputTokens", 2048)
                    })
                }

                OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { writer ->
                    writer.write(requestJson.toString())
                    writer.flush()
                }

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader(InputStreamReader(connection.inputStream, StandardCharsets.UTF_8)).use { reader ->
                        val response = StringBuilder()
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            if (response.length > MAX_RESPONSE_SIZE) break
                            response.append(line)
                        }
                        val jsonResponse = JSONObject(response.toString())
                        val candidates = jsonResponse.getJSONArray("candidates")
                        val content = candidates.getJSONObject(0).getJSONObject("content")
                        val parts = content.getJSONArray("parts")
                        val text = parts.getJSONObject(0).getString("text")
                        android.util.Log.i("DainsleifRepo", "Gemini API OK, length=${text.length}")
                        text.trim()
                    }
                } else {
                    // При ошибке inputStream пуст — читаем errorStream
                    val errorBody = try {
                        connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "(no error body)"
                    } catch (_: Exception) { "(unreadable)" }
                    android.util.Log.e("DainsleifRepo", "Gemini API HTTP $responseCode: $errorBody")
                    null
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            android.util.Log.e(
                "DainsleifRepo",
                "Gemini API call failed [${e.javaClass.simpleName}]: ${e.message}"
            )
            null
        }
    }

    /**
     * Формирует единый текстовый промпт для Gemini Nano (offline) из истории чата.
     * Выделено в хелпер чтобы не дублировать код в трёх местах.
     */
    private fun buildNanoPrompt(systemPrompt: String, history: List<ChatMessage>): String =
        buildString {
            append(systemPrompt)
            append("\n\nИстория диалога:\n")
            history.forEach { msg ->
                val speaker = if (msg.isUser) "Пользователь (миледи)" else "Дайнслейф"
                append("$speaker: ${msg.text}\n")
            }
            append("Дайнслейф:")
        }

    // ── Публичные методы репозитория ──────────────────────────────────────────

    override fun getResponse(thoughtText: String, mood: String?): Flow<String> = flow {
        val systemPrompt = "Ты Дайнслейф из Genshin Impact (Хранитель ветвей). Твоя речь глубоко философична, мудра, меланхолична, наполнена метафорами времени, судеб, звезд и путешествий. Ты поддерживаешь и подбадриваешь благородного пользователя. Обращайся к ней исключительно уважительно, используя только титулы «миледи», «моя госпожа» или «госпожа», и никогда не называй её по имени Regina или Регина. Отвечай на русском языке, лаконично (не более 3-4 предложений), сохраняя таинственность и теплоту."
        val userText = "Миледи записала мысль: \"$thoughtText\". Настроение сегодня: \"${mood ?: "неизвестно"}\". Напиши поддерживающий совет."

        val online = try { isOnline() } catch (_: Exception) { false }

        if (online) {
            val contents = JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().apply { put("text", userText) }))
            })
            val apiResult = callGeminiApi(systemPrompt, contents)
            if (apiResult != null) {
                emit(apiResult)
                return@flow
            }
        }

        // Fallback: Gemini Nano (offline) → эвристика
        val nanoResponse = generateOnDevice("$systemPrompt\n\n$userText")
        emit(nanoResponse ?: getOfflineResponse(thoughtText, mood))
    }.flowOn(Dispatchers.IO)

    private fun isOnline(): Boolean {
        return try {
            val network = connectivityManager.activeNetwork ?: return false
            val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
            when {
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun isWifiConnected(): Boolean {
        return try {
            val network = connectivityManager.activeNetwork ?: return false
            val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (e: Exception) {
            false
        }
    }

    private fun getOfflineResponse(thoughtText: String, mood: String?): String {
        val lowerText = thoughtText.lowercase()
        
        return when {
            sadnessKeywords.any { lowerText.contains(it) } -> {
                "Я чувствую вашу печаль сквозь эти строки, миледи. Но помните: даже самые длинные ночи в Тейвате всегда сменяются рассветом. Не несите это бремя в одиночестве."
            }
            tiredKeywords.any { lowerText.contains(it) } -> {
                "Усталость — это знак того, что ваша душа отдала много сил этому миру. Отдохните под сенью ветвей времени, миледи. Ваше путешествие подождет."
            }
            joyKeywords.any { lowerText.contains(it) } -> {
                "Ваша радость — редкий и драгоценный свет в этой бесконечной вселенной. Сберегите это тепло в своем сердце, миледи. Оно согреет вас в будущем."
            }
            mood == "темно" -> {
                "Меланхолия укутала ваши мысли, миледи. Но помните: в самой глубокой темноте звезды сияют чище всего. Ваш путь продолжается."
            }
            mood == "остро" -> {
                "Напряжение терзает ваш разум. Сделайте глубокий вдох, миледи. Нити судьбы могут казаться запутанными, но вы в силах их распутать."
            }
            else -> {
                offlineQuotes.random()
            }
        }
    }

    override fun getChatResponse(history: List<ChatMessage>): Flow<String> = flow {
        val systemPrompt = "Ты Дайнслейф из Genshin Impact (Хранитель ветвей). Твоя речь глубоко философична, мудра, меланхолична, наполнена метафорами времени, судеб, звезд и путешествий. Ты поддерживаешь и подбадриваешь благородного пользователя. Обращайся к ней исключительно уважительно, используя только титулы «миледи», «моя госпожа» или «госпожа», и никогда не называй её по имени Regina или Регина. Отвечай на русском языке, лаконично (не более 3-4 предложений), сохраняя таинственность и теплоту. " +
            "Если пользователь просит тебя записать мысль в дневник (например: 'запиши', 'сохрани в дневник', 'добавь в летопись') или установить настроение (например: 'поставь настроение тепло', 'установи настроение темно'), добавь в САМЫЙ КОНЕЦ своего ответа специальный скрытый тег в формате: [ACTION:ADD_THOUGHT text=\"текст для сохранения\"] или [ACTION:SET_MOOD mood=\"тихо|темно|остро|тепло\"]. Текст для сохранения (параметр text в ADD_THOUGHT) должен быть подробным, глубоким и содержательным (не менее 10-15 слов). Сформулируй его красивым литературным языком от третьего лица как подробное описание душевного состояния и размышлений миледи, полностью отражающее основное содержание, чувства и детали её сообщения, избегая пустых и банальных фраз. Пожалуйста, не выдумывай другие теги."

        val online = try { isOnline() } catch (_: Exception) { false }

        if (online) {
            val mergedList = mutableListOf<JSONObject>()
            var lastRole: String? = null
            var currentText = StringBuilder()

            history.forEach { msg ->
                val role = if (msg.isUser) "user" else "model"
                if (role == lastRole) {
                    currentText.append("\n\n").append(msg.text)
                } else {
                    if (lastRole != null) {
                        mergedList.add(JSONObject().apply {
                            put("role", lastRole)
                            put("parts", JSONArray().put(JSONObject().apply { put("text", currentText.toString()) }))
                        })
                    }
                    lastRole = role
                    currentText = StringBuilder(msg.text)
                }
            }
            if (lastRole != null) {
                mergedList.add(JSONObject().apply {
                    put("role", lastRole)
                    put("parts", JSONArray().put(JSONObject().apply { put("text", currentText.toString()) }))
                })
            }

            // Gemini API strict rule: first message must be from "user"
            if (mergedList.isNotEmpty() && mergedList.first().getString("role") == "model") {
                mergedList.add(0, JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().apply { put("text", "Привет.") }))
                })
            }
            
            // Gemini API strict rule: last message must be from "user" (since model is generating the next one)
            if (mergedList.isNotEmpty() && mergedList.last().getString("role") == "model") {
                mergedList.add(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().apply { put("text", "...") }))
                })
            }

            val contents = JSONArray()
            mergedList.forEach { contents.put(it) }

            val apiResult = callGeminiApi(systemPrompt, contents)
            if (apiResult != null) {
                emit(apiResult)
                return@flow
            }
        }

        // Fallback: Gemini Nano (offline) → эвристика
        val nanoResponse = generateOnDevice(buildNanoPrompt(systemPrompt, history))
        emit(nanoResponse ?: getOfflineChatResponse(history))
    }.flowOn(Dispatchers.IO)

    private fun getOfflineChatResponse(history: List<ChatMessage>): String {
        val lastUserMsgOriginal = history.lastOrNull { it.isUser }?.text ?: ""
        val lastUserMsg = lastUserMsgOriginal.lowercase()
        
        fun extractThoughtText(msg: String): String {
            var clean = msg.replace("дайнслейф", "", ignoreCase = true)
                .replace("запиши", "", ignoreCase = true)
                .replace("сохрани", "", ignoreCase = true)
                .replace("мысль", "", ignoreCase = true)
                .replace("в дневник", "", ignoreCase = true)
                .replace("в летопись", "", ignoreCase = true)
                .trim()
            if (clean.startsWith(",") || clean.startsWith(":") || clean.startsWith(" ") || clean.startsWith("\"") || clean.startsWith("«")) {
                clean = clean.substring(1).trim()
            }
            if (clean.endsWith("\"") || clean.endsWith("»")) {
                clean = clean.substring(0, clean.length - 1).trim()
            }
            return clean.ifBlank { "Миледи зафиксировала мгновение своей судьбы." }
        }

        return when {
            lastUserMsg.contains("запиши") || lastUserMsg.contains("сохрани") || lastUserMsg.contains("добавь в") -> {
                val extracted = extractThoughtText(lastUserMsgOriginal)
                val poeticSummary = "Миледи зафиксировала в летописи свои размышления: «$extracted»"
                "Да будет так, миледи. Ваши слова достойны остаться в памяти времени. Я сохранил их в вашей летописи. [ACTION:ADD_THOUGHT text=\"$poeticSummary\"]"
            }
            lastUserMsg.contains("настроение") -> {
                when {
                    lastUserMsg.contains("тепло") -> "Я уловил ваше настроение, миледи, и отразил его на небесах судьбы. Настроение установлено как «тепло». [ACTION:SET_MOOD mood=\"тепло\"]"
                    lastUserMsg.contains("тихо") -> "Я уловил ваше настроение, миледи, и отразил его на небесах судьбы. Настроение установлено как «тихо». [ACTION:SET_MOOD mood=\"тихо\"]"
                    lastUserMsg.contains("темно") -> "Я уловил ваше настроение, миледи, и отразил его на небесах судьбы. Настроение установлено как «темно». [ACTION:SET_MOOD mood=\"темно\"]"
                    lastUserMsg.contains("остро") -> "Я уловил ваше настроение, миледи, и отразил его на небесах судьбы. Настроение установлено как «остро». [ACTION:SET_MOOD mood=\"остро\"]"
                    else -> "Настроение подобно ветру — переменчиво и неуловимо. Какое именно вы желаете установить, миледи?"
                }
            }
            lastUserMsg.contains("привет") || lastUserMsg.contains("здравствуй") || lastUserMsg.contains("приветствую") || lastUserMsg.contains("hello") || lastUserMsg.contains("hi") || lastUserMsg.contains("hey") -> {
                "Приветствую вас, миледи. Хранитель ветвей рад видеть ваш благородный свет в этой бесконечной мгле. О чем вы желаете поведать мне сегодня?"
            }
            lastUserMsg.contains("судьб") || lastUserMsg.contains("будущ") || lastUserMsg.contains("путь") || lastUserMsg.contains("что делать") || lastUserMsg.contains("destiny") || lastUserMsg.contains("future") || lastUserMsg.contains("path") || lastUserMsg.contains("way") -> {
                "Пути судьбы сокрыты от праздных глаз, миледи. Мы лишь пишем свои строки в книге времени, не зная финала. Но ваш выбор здесь и сейчас — это единственный верный ориентир."
            }
            lastUserMsg.contains("кто ты") || lastUserMsg.contains("о себе") || lastUserMsg.contains("дайнслейф") || lastUserMsg.contains("who are you") || lastUserMsg.contains("dainsleif") -> {
                "Я — Дайнслейф, хранитель ветвей времени. Мой долг — свидетельствовать о путях, которые выбирают благородные души вроде вашей, миледи, и оберегать память о былом."
            }
            lastUserMsg.contains("спасибо") || lastUserMsg.contains("благодар") || lastUserMsg.contains("thank") -> {
                "Не стоит благодарности, миледи. Ваш свет — ваш собственный ориентир в темноте, я лишь помогаю вам разглядеть его на вашем благородном пути."
            }
            sadnessKeywords.any { lastUserMsg.contains(it) } -> {
                val extracted = extractThoughtText(lastUserMsgOriginal)
                val poeticSummary = "В минуту душевной печали миледи обратилась к звездам со словами: «$extracted»"
                "Я чувствую вашу тревогу и печаль сквозь эти строки, моя госпожа. Трудные времена — это лишь перекрестки на пути к далеким звездам. Ваша грусть утихнет, миледи. Желаете ли вы, чтобы я бережно сохранил эту мысль в летопись? [ACTION:ADD_THOUGHT text=\"$poeticSummary\"]"
            }
            tiredKeywords.any { lastUserMsg.contains(it) } -> {
                "Усталость — знак того, что ваша благородная душа отдала слишком много сил этому миру. Позвольте себе привал под звездами, миледи. Ваше путешествие подождет. Желаете ли вы зафиксировать настроение тихого привала? [ACTION:SET_MOOD mood=\"тихо\"]"
            }
            else -> {
                offlineQuotes.random()
            }
        }
    }

    override fun getLocalMessagesFlow(): Flow<List<ChatMessage>> {
        return chatMessageDao.getAllMessagesFlow().map { entities ->
            entities.map { it.toDomain() }
        }.flowOn(Dispatchers.IO)
    }

    override suspend fun saveLocalMessage(message: ChatMessage) {
        chatMessageDao.insertMessage(message.toEntity())
    }

    override suspend fun markActionExecuted(id: String) {
        chatMessageDao.markActionExecuted(id)
    }

    override suspend fun clearChatHistory() {
        chatMessageDao.deleteAllMessages()
    }
}
