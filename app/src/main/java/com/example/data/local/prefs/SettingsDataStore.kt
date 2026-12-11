package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ConstitutionReadingMode
import com.example.domain.model.ConstitutionReadingPosition
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

class SettingsDataStore(context: Context) {
    private val appContext = context.applicationContext
    private val translationHintKey = booleanPreferencesKey("translation_hint_enabled")
    private val colorThemeKey = stringPreferencesKey("color_theme_id")
    private val fontFamilyKey = stringPreferencesKey("font_family_id")
    private val ttsSpeechRateKey = floatPreferencesKey("tts_speech_rate")
    private val ttsPitchKey = floatPreferencesKey("tts_pitch")
    private val ttsSpeakContextKey = booleanPreferencesKey("tts_speak_context")
    private val ttsAutoSpeakNewCardKey = booleanPreferencesKey("tts_auto_speak_new_card")
    private val personalExamDateKey = longPreferencesKey("personal_exam_date_millis")
    private val studyTimerEnabledKey = booleanPreferencesKey("study_timer_enabled")
    private val studyTimerMinutesKey = intPreferencesKey("study_timer_minutes")
    private val constitutionReadingModeKey = stringPreferencesKey("constitution_reading_mode")
    private val constitutionSectionIdKey = stringPreferencesKey("constitution_selected_section_id")
    private val constitutionScrollIndexKey = intPreferencesKey("constitution_scroll_item_index")
    private val constitutionScrollOffsetKey = intPreferencesKey("constitution_scroll_item_offset")

    val userSettings: Flow<UserSettings> = appContext.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserSettings(
                translationHintEnabled = prefs[translationHintKey] ?: true,
                colorThemeId = prefs[colorThemeKey],
                fontFamilyId = prefs[fontFamilyKey],
                ttsSpeechRate = (prefs[ttsSpeechRateKey] ?: 0.9f).coerceIn(0.5f, 1.5f),
                ttsPitch = (prefs[ttsPitchKey] ?: 1.0f).coerceIn(0.7f, 1.4f),
                ttsSpeakContext = prefs[ttsSpeakContextKey] ?: false,
                ttsAutoSpeakOnNewCard = prefs[ttsAutoSpeakNewCardKey] ?: false,
                personalExamDateMillis = prefs[personalExamDateKey],
                studyTimerEnabled = prefs[studyTimerEnabledKey] ?: false,
                studyTimerMinutes = UserSettings.normalizeStudyTimerMinutes(
                    prefs[studyTimerMinutesKey] ?: UserSettings.DEFAULT_STUDY_TIMER_MINUTES
                )
            )
        }

    val translationHintEnabled: Flow<Boolean> = userSettings.map { it.translationHintEnabled }
    val personalExamDateMillis: Flow<Long?> = userSettings.map { it.personalExamDateMillis }

    val constitutionReadingPosition: Flow<ConstitutionReadingPosition> = appContext.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val modeName = prefs[constitutionReadingModeKey]
            val mode = ConstitutionReadingMode.entries.firstOrNull { it.name == modeName }
                ?: ConstitutionReadingMode.PARALLEL
            ConstitutionReadingPosition(
                readingMode = mode,
                selectedSectionId = prefs[constitutionSectionIdKey]?.takeIf { it.isNotBlank() },
                firstVisibleItemIndex = (prefs[constitutionScrollIndexKey] ?: 0).coerceAtLeast(0),
                firstVisibleItemScrollOffset = (prefs[constitutionScrollOffsetKey] ?: 0).coerceAtLeast(0)
            )
        }

    suspend fun setTranslationHintEnabled(enabled: Boolean) {
        appContext.dataStore.edit { prefs ->
            prefs[translationHintKey] = enabled
        }
    }

    suspend fun setColorThemeId(themeId: String) {
        appContext.dataStore.edit { prefs ->
            prefs[colorThemeKey] = themeId
        }
    }

    suspend fun setFontFamilyId(fontId: String) {
        appContext.dataStore.edit { prefs ->
            prefs[fontFamilyKey] = fontId
        }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        appContext.dataStore.edit { prefs ->
            prefs[ttsSpeechRateKey] = rate.coerceIn(0.5f, 1.5f)
        }
    }

    suspend fun setTtsPitch(pitch: Float) {
        appContext.dataStore.edit { prefs ->
            prefs[ttsPitchKey] = pitch.coerceIn(0.7f, 1.4f)
        }
    }

    suspend fun setTtsSpeakContext(enabled: Boolean) {
        appContext.dataStore.edit { prefs ->
            prefs[ttsSpeakContextKey] = enabled
        }
    }

    suspend fun setTtsAutoSpeakOnNewCard(enabled: Boolean) {
        appContext.dataStore.edit { prefs ->
            prefs[ttsAutoSpeakNewCardKey] = enabled
        }
    }

    suspend fun setPersonalExamDateMillis(epochMillis: Long?) {
        appContext.dataStore.edit { prefs ->
            if (epochMillis == null) {
                prefs.remove(personalExamDateKey)
            } else {
                prefs[personalExamDateKey] = epochMillis
            }
        }
    }

    suspend fun setStudyTimerEnabled(enabled: Boolean) {
        appContext.dataStore.edit { prefs ->
            prefs[studyTimerEnabledKey] = enabled
        }
    }

    suspend fun setStudyTimerMinutes(minutes: Int) {
        appContext.dataStore.edit { prefs ->
            prefs[studyTimerMinutesKey] = UserSettings.normalizeStudyTimerMinutes(minutes)
        }
    }

    suspend fun setConstitutionReadingPosition(position: ConstitutionReadingPosition) {
        appContext.dataStore.edit { prefs ->
            prefs[constitutionReadingModeKey] = position.readingMode.name
            val sectionId = position.selectedSectionId?.takeIf { it.isNotBlank() }
            if (sectionId == null) {
                prefs.remove(constitutionSectionIdKey)
            } else {
                prefs[constitutionSectionIdKey] = sectionId
            }
            prefs[constitutionScrollIndexKey] = position.firstVisibleItemIndex.coerceAtLeast(0)
            prefs[constitutionScrollOffsetKey] = position.firstVisibleItemScrollOffset.coerceAtLeast(0)
        }
    }
}
