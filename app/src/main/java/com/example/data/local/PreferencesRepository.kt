package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.FuriganaMode
import com.example.data.model.SchedulerType
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cardsDataStore: DataStore<Preferences> by preferencesDataStore(name = "cards_preferences")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val SCHEDULER_TYPE = stringPreferencesKey("scheduler_type")
        val DESIRED_RETENTION = floatPreferencesKey("desired_retention")
        val LEARNING_STEPS = stringPreferencesKey("learning_steps")
        val FURIGANA_MODE = stringPreferencesKey("furigana_mode")
        val SHOW_ROMAJI = booleanPreferencesKey("show_romaji")
        val AUTO_PLAY_AUDIO = booleanPreferencesKey("auto_play_audio")
        val DAILY_NEW_LIMIT = intPreferencesKey("daily_new_limit")
        val DAILY_REVIEW_LIMIT = intPreferencesKey("daily_review_limit")
        val LAST_CLOUD_SYNC = longPreferencesKey("last_cloud_sync_millis")
    }

    val preferences: Flow<AppPreferences> = context.cardsDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            schedulerType = SchedulerType.fromCode(prefs[Keys.SCHEDULER_TYPE]),
            desiredRetention = (prefs[Keys.DESIRED_RETENTION] ?: 0.90f).coerceIn(0.75f, 0.97f),
            learningStepsMinutes = prefs[Keys.LEARNING_STEPS] ?: "1 10",
            furiganaMode = FuriganaMode.fromCode(prefs[Keys.FURIGANA_MODE]),
            showRomaji = prefs[Keys.SHOW_ROMAJI] ?: true,
            autoPlayAudio = prefs[Keys.AUTO_PLAY_AUDIO] ?: false,
            dailyNewLimit = (prefs[Keys.DAILY_NEW_LIMIT] ?: 20).coerceIn(1, 200),
            dailyReviewLimit = (prefs[Keys.DAILY_REVIEW_LIMIT] ?: 200).coerceIn(10, 1000),
            lastCloudSyncAtMillis = prefs[Keys.LAST_CLOUD_SYNC] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.cardsDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.cardsDataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setSchedulerType(type: SchedulerType) {
        context.cardsDataStore.edit { it[Keys.SCHEDULER_TYPE] = type.code }
    }

    suspend fun setDesiredRetention(retention: Float) {
        context.cardsDataStore.edit { it[Keys.DESIRED_RETENTION] = retention.coerceIn(0.75f, 0.97f) }
    }

    suspend fun setLearningSteps(steps: String) {
        context.cardsDataStore.edit { it[Keys.LEARNING_STEPS] = steps.trim().ifEmpty { "1 10" } }
    }

    suspend fun setFuriganaMode(mode: FuriganaMode) {
        context.cardsDataStore.edit { it[Keys.FURIGANA_MODE] = mode.code }
    }

    suspend fun setShowRomaji(show: Boolean) {
        context.cardsDataStore.edit { it[Keys.SHOW_ROMAJI] = show }
    }

    suspend fun setAutoPlayAudio(autoPlay: Boolean) {
        context.cardsDataStore.edit { it[Keys.AUTO_PLAY_AUDIO] = autoPlay }
    }

    suspend fun setDailyNewLimit(limit: Int) {
        context.cardsDataStore.edit { it[Keys.DAILY_NEW_LIMIT] = limit.coerceIn(1, 200) }
    }

    suspend fun setDailyReviewLimit(limit: Int) {
        context.cardsDataStore.edit { it[Keys.DAILY_REVIEW_LIMIT] = limit.coerceIn(10, 1000) }
    }

    suspend fun setLastCloudSync(timestampMillis: Long) {
        context.cardsDataStore.edit { it[Keys.LAST_CLOUD_SYNC] = timestampMillis }
    }
}
