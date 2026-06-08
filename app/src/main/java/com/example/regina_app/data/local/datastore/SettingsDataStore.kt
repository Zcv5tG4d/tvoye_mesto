package com.example.regina_app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val context = context
    private val DARK_THEME       = booleanPreferencesKey("dark_theme")
    private val BIOMETRIC_LOCK   = booleanPreferencesKey("biometric_lock")
    /** Личный API-ключ Gemini, введённый пользователем. Пустая строка = не задан. */
    private val GEMINI_API_KEY   = stringPreferencesKey("gemini_api_key")
    private val LOCAL_AI_ENABLED = booleanPreferencesKey("local_ai_enabled")
    private val LAST_REACTED_CONTEXT = stringPreferencesKey("last_reacted_context")
    private val LAST_REACTED_MOOD = stringPreferencesKey("last_reacted_mood")
    private val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
    private val LOCAL_MODEL_DOWNLOADED = booleanPreferencesKey("local_model_downloaded")

    val darkThemeFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[DARK_THEME] ?: true }

    val biometricLockFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[BIOMETRIC_LOCK] ?: false }

    /** Поток личного ключа Gemini. Пустая строка означает «не задан». */
    val geminiApiKeyFlow: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[GEMINI_API_KEY] ?: "" }

    val localAiEnabledFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[LOCAL_AI_ENABLED] ?: false }

    val downloadWifiOnlyFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[DOWNLOAD_WIFI_ONLY] ?: true }

    val localModelDownloadedFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[LOCAL_MODEL_DOWNLOADED] ?: false }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[DARK_THEME] = enabled }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setGeminiApiKey(key: String) {
        context.dataStore.edit { it[GEMINI_API_KEY] = key.trim() }
    }

    suspend fun setLocalAiEnabled(enabled: Boolean) {
        context.dataStore.edit { it[LOCAL_AI_ENABLED] = enabled }
    }

    suspend fun setDownloadWifiOnly(enabled: Boolean) {
        context.dataStore.edit { it[DOWNLOAD_WIFI_ONLY] = enabled }
    }

    suspend fun setLocalModelDownloaded(downloaded: Boolean) {
        context.dataStore.edit { it[LOCAL_MODEL_DOWNLOADED] = downloaded }
    }

    val lastReactedContextFlow: Flow<String?> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[LAST_REACTED_CONTEXT] }

    val lastReactedMoodFlow: Flow<String?> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { it[LAST_REACTED_MOOD] }

    suspend fun setLastReactedContext(contextText: String?) {
        context.dataStore.edit { prefs ->
            if (contextText == null) prefs.remove(LAST_REACTED_CONTEXT)
            else prefs[LAST_REACTED_CONTEXT] = contextText
        }
    }

    suspend fun setLastReactedMood(mood: String?) {
        context.dataStore.edit { prefs ->
            if (mood == null) prefs.remove(LAST_REACTED_MOOD)
            else prefs[LAST_REACTED_MOOD] = mood
        }
    }
}
