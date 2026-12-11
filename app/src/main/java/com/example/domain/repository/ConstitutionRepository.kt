package com.example.domain.repository

import com.example.domain.model.BuiltInMarkerOverride
import com.example.domain.model.ConstitutionDocument
import com.example.domain.model.ConstitutionReadingPosition
import com.example.domain.model.CustomMarker
import com.example.domain.model.ExamAttempt
import com.example.domain.model.ExamQuestion
import com.example.domain.model.LegalTerm
import com.example.domain.model.OverallStats
import com.example.domain.model.QuestionMistake
import com.example.domain.model.TermMistake
import com.example.domain.model.TermProgress
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface ConstitutionRepository {
    suspend fun getAllQuestions(): List<ExamQuestion>
    suspend fun getAllTerms(): List<LegalTerm>
    suspend fun getExamQuestions(count: Int = 20): List<ExamQuestion>
    suspend fun getConstitutionDocument(): ConstitutionDocument

    fun observeTermProgress(): Flow<Map<String, TermProgress>>
    fun observeQuestionMistakes(): Flow<List<QuestionMistake>>
    fun observeTermMistakes(): Flow<List<TermMistake>>
    fun observeExamAttempts(): Flow<List<ExamAttempt>>
    fun observeOverallStats(): Flow<OverallStats>
    fun observeTranslationHintEnabled(): Flow<Boolean>
    fun observePersonalExamDateMillis(): Flow<Long?>
    fun observeUserSettings(): Flow<UserSettings>
    fun observeConstitutionReadingPosition(): Flow<ConstitutionReadingPosition>
    fun observeCustomMarkers(): Flow<List<CustomMarker>>
    fun observeBuiltInMarkerOverrides(): Flow<List<BuiltInMarkerOverride>>

    suspend fun setTranslationHintEnabled(enabled: Boolean)
    suspend fun setPersonalExamDateMillis(epochMillis: Long?)
    suspend fun setColorThemeId(themeId: String)
    suspend fun setFontFamilyId(fontId: String)
    suspend fun setTtsSpeechRate(rate: Float)
    suspend fun setTtsPitch(pitch: Float)
    suspend fun setTtsSpeakContext(enabled: Boolean)
    suspend fun setTtsAutoSpeakOnNewCard(enabled: Boolean)
    suspend fun setStudyTimerEnabled(enabled: Boolean)
    suspend fun setStudyTimerMinutes(minutes: Int)
    suspend fun saveConstitutionReadingPosition(position: ConstitutionReadingPosition)
    suspend fun recordTermReview(termId: String, known: Boolean)
    suspend fun recordExamAttempt(
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int,
        passed: Boolean,
        answeredQuestionIds: List<String>,
        missedQuestionIds: List<String>
    )
    suspend fun recordMistakeQuestionResult(questionId: String, isCorrect: Boolean)
    suspend fun recordMistakeTermResult(termId: String, isCorrect: Boolean)
    suspend fun addCustomMarker(termLt: String, translationRu: String, sourceArticleNumber: String): Long
    suspend fun updateCustomMarker(marker: CustomMarker)
    suspend fun deleteCustomMarker(markerId: Long)
    suspend fun saveBuiltInMarkerOverride(override: BuiltInMarkerOverride)
    suspend fun deleteBuiltInMarker(builtInKey: String, termLt: String, translationRu: String)
    suspend fun restoreBuiltInMarkers()
    suspend fun resetAllProgress()
}
