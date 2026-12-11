package com.example.data.repository

import com.example.data.local.db.BuiltInMarkerOverrideEntity
import com.example.data.local.db.ConstitutionDao
import com.example.data.local.db.CustomMarkerEntity
import com.example.data.local.db.ExamAttemptEntity
import com.example.data.local.db.MasteredQuestionEntity
import com.example.data.local.db.QuestionMistakeEntity
import com.example.data.local.db.TermProgressEntity
import com.example.data.local.json.AssetConstitutionLoader
import com.example.data.local.json.ConstitutionDataset
import com.example.data.local.prefs.SettingsDataStore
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
import com.example.domain.repository.ConstitutionRepository
import com.example.domain.spacedrepetition.SpacedRepetitionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.roundToInt

class ConstitutionRepositoryImpl(
    private val loader: AssetConstitutionLoader,
    private val dao: ConstitutionDao,
    private val settingsDataStore: SettingsDataStore
) : ConstitutionRepository {

    private val datasetMutex = Mutex()
    private var cachedDataset: ConstitutionDataset? = null

    private val documentMutex = Mutex()
    private var cachedDocument: ConstitutionDocument? = null

    private suspend fun getDataset(): ConstitutionDataset {
        cachedDataset?.let { return it }
        return datasetMutex.withLock {
            cachedDataset ?: loader.loadDataset().also { cachedDataset = it }
        }
    }

    private fun datasetFlow(): Flow<ConstitutionDataset> = flow {
        emit(getDataset())
    }

    override suspend fun getAllQuestions(): List<ExamQuestion> = getDataset().questions

    override suspend fun getAllTerms(): List<LegalTerm> = getDataset().terms

    override suspend fun getExamQuestions(count: Int): List<ExamQuestion> {
        val all = getDataset().questions
        return all.shuffled().take(count.coerceAtMost(all.size))
    }

    override suspend fun getConstitutionDocument(): ConstitutionDocument {
        cachedDocument?.let { return it }
        return documentMutex.withLock {
            cachedDocument ?: loader.loadConstitutionDocument().also { cachedDocument = it }
        }
    }

    override fun observeTermProgress(): Flow<Map<String, TermProgress>> =
        dao.observeTermProgress().map { entities ->
            entities.associate { it.termId to it.toDomain() }
        }

    override fun observeQuestionMistakes(): Flow<List<QuestionMistake>> =
        combine(datasetFlow(), dao.observeQuestionMistakes()) { dataset, mistakes ->
            val questionMap = dataset.questions.associateBy { it.id }
            mistakes.mapNotNull { entity ->
                val q = questionMap[entity.questionId] ?: return@mapNotNull null
                QuestionMistake(
                    question = q,
                    consecutiveCorrect = entity.consecutiveCorrect,
                    errorCount = entity.errorCount,
                    lastMissedAtMillis = entity.lastMissedAtMillis
                )
            }
        }

    override fun observeTermMistakes(): Flow<List<TermMistake>> =
        combine(datasetFlow(), dao.observeTermProgress()) { dataset, progressList ->
            val termMap = dataset.terms.associateBy { it.id }
            progressList
                .filter { it.needsMistakeDrill }
                .sortedByDescending { it.lastReviewedAtMillis }
                .mapNotNull { entity ->
                    val term = termMap[entity.termId] ?: return@mapNotNull null
                    TermMistake(
                        term = term,
                        consecutiveCorrect = entity.consecutiveCorrect,
                        totalReviews = entity.totalReviews,
                        lastReviewedAtMillis = entity.lastReviewedAtMillis
                    )
                }
        }

    override fun observeExamAttempts(): Flow<List<ExamAttempt>> =
        dao.observeExamAttempts().map { list -> list.map { it.toDomain() } }

    override fun observeOverallStats(): Flow<OverallStats> =
        combine(
            datasetFlow(),
            dao.observeTermProgress(),
            dao.observeQuestionMistakes(),
            dao.observeMasteredQuestions(),
            dao.observeExamAttempts()
        ) { dataset, termProgress, questionMistakes, masteredQuestions, attempts ->
            val totalTerms = dataset.terms.size
            val totalQuestions = dataset.questions.size

            val masteredTermsCount = termProgress.count { it.repetitionLevel >= 1 && !it.needsMistakeDrill }
            val termMistakeCount = termProgress.count { it.needsMistakeDrill }
            val masteredQuestionsCount = masteredQuestions.size.coerceAtMost(totalQuestions)

            val examsPassedCount = attempts.count { it.passed }
            val totalExamsCount = attempts.size
            val averageScorePercent = if (attempts.isEmpty()) {
                0
            } else {
                attempts.map { (it.score.toFloat() / it.totalQuestions.coerceAtLeast(1)) * 100f }
                    .average()
                    .roundToInt()
            }

            // Readiness: 40% mastered terms + 40% mastered questions + 20% exam average/pass bonus
            val termsRatio = if (totalTerms > 0) masteredTermsCount.toFloat() / totalTerms else 0f
            val questionsRatio = if (totalQuestions > 0) masteredQuestionsCount.toFloat() / totalQuestions else 0f
            val examFactor = if (attempts.isEmpty()) 0f else (averageScorePercent / 100f).coerceIn(0f, 1f)
            val readinessPercent = ((termsRatio * 0.40f + questionsRatio * 0.40f + examFactor * 0.20f) * 100f)
                .roundToInt()
                .coerceIn(0, 100)

            OverallStats(
                readinessPercent = readinessPercent,
                masteredTermsCount = masteredTermsCount,
                totalTermsCount = totalTerms,
                masteredQuestionsCount = masteredQuestionsCount,
                totalQuestionsCount = totalQuestions,
                examsPassedCount = examsPassedCount,
                totalExamsCount = totalExamsCount,
                averageScorePercent = averageScorePercent,
                activeMistakesCount = questionMistakes.size + termMistakeCount,
                recentAttempts = attempts.map { it.toDomain() }
            )
        }

    override fun observeTranslationHintEnabled(): Flow<Boolean> =
        settingsDataStore.translationHintEnabled

    override fun observePersonalExamDateMillis(): Flow<Long?> =
        settingsDataStore.personalExamDateMillis

    override fun observeUserSettings(): Flow<UserSettings> =
        settingsDataStore.userSettings

    override fun observeConstitutionReadingPosition(): Flow<ConstitutionReadingPosition> =
        settingsDataStore.constitutionReadingPosition

    override fun observeCustomMarkers(): Flow<List<CustomMarker>> =
        dao.observeCustomMarkers().map { list -> list.map { it.toDomain() } }

    override fun observeBuiltInMarkerOverrides(): Flow<List<BuiltInMarkerOverride>> =
        dao.observeBuiltInMarkerOverrides().map { list -> list.map { it.toDomain() } }

    override suspend fun setTranslationHintEnabled(enabled: Boolean) {
        settingsDataStore.setTranslationHintEnabled(enabled)
    }

    override suspend fun setPersonalExamDateMillis(epochMillis: Long?) {
        settingsDataStore.setPersonalExamDateMillis(epochMillis)
    }

    override suspend fun setColorThemeId(themeId: String) {
        settingsDataStore.setColorThemeId(themeId)
    }

    override suspend fun setFontFamilyId(fontId: String) {
        settingsDataStore.setFontFamilyId(fontId)
    }

    override suspend fun setTtsSpeechRate(rate: Float) {
        settingsDataStore.setTtsSpeechRate(rate)
    }

    override suspend fun setTtsPitch(pitch: Float) {
        settingsDataStore.setTtsPitch(pitch)
    }

    override suspend fun setTtsSpeakContext(enabled: Boolean) {
        settingsDataStore.setTtsSpeakContext(enabled)
    }

    override suspend fun setTtsAutoSpeakOnNewCard(enabled: Boolean) {
        settingsDataStore.setTtsAutoSpeakOnNewCard(enabled)
    }

    override suspend fun setStudyTimerEnabled(enabled: Boolean) {
        settingsDataStore.setStudyTimerEnabled(enabled)
    }

    override suspend fun setStudyTimerMinutes(minutes: Int) {
        settingsDataStore.setStudyTimerMinutes(minutes)
    }

    override suspend fun saveConstitutionReadingPosition(position: ConstitutionReadingPosition) {
        settingsDataStore.setConstitutionReadingPosition(position)
    }

    override suspend fun recordTermReview(termId: String, known: Boolean) {
        val current = dao.getTermProgress(termId)?.toDomain()
        val updated = SpacedRepetitionEngine.calculateNextReview(
            termId = termId,
            current = current,
            known = known
        )
        dao.upsertTermProgress(TermProgressEntity.fromDomain(updated))
    }

    override suspend fun recordExamAttempt(
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int,
        passed: Boolean,
        answeredQuestionIds: List<String>,
        missedQuestionIds: List<String>
    ) {
        val now = System.currentTimeMillis()
        dao.insertExamAttempt(
            ExamAttemptEntity(
                timestampMillis = now,
                score = score,
                totalQuestions = totalQuestions,
                durationSeconds = durationSeconds,
                passed = passed,
                missedQuestionIdsCsv = missedQuestionIds.joinToString(",")
            )
        )

        val missedSet = missedQuestionIds.toSet()
        for (questionId in answeredQuestionIds) {
            if (questionId in missedSet) {
                val existing = dao.getQuestionMistake(questionId)
                dao.upsertQuestionMistake(
                    QuestionMistakeEntity(
                        questionId = questionId,
                        consecutiveCorrect = 0,
                        errorCount = (existing?.errorCount ?: 0) + 1,
                        lastMissedAtMillis = now
                    )
                )
                dao.deleteMasteredQuestion(questionId)
            } else {
                val existingMistake = dao.getQuestionMistake(questionId)
                if (existingMistake == null) {
                    dao.upsertMasteredQuestion(
                        MasteredQuestionEntity(
                            questionId = questionId,
                            masteredAtMillis = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun recordMistakeQuestionResult(questionId: String, isCorrect: Boolean) {
        val now = System.currentTimeMillis()
        val existing = dao.getQuestionMistake(questionId) ?: return
        if (isCorrect) {
            val newStreak = existing.consecutiveCorrect + 1
            if (newStreak >= SpacedRepetitionEngine.MASTERY_STREAK_REQUIRED) {
                dao.deleteQuestionMistake(questionId)
                dao.upsertMasteredQuestion(
                    MasteredQuestionEntity(
                        questionId = questionId,
                        masteredAtMillis = now
                    )
                )
            } else {
                dao.upsertQuestionMistake(
                    existing.copy(consecutiveCorrect = newStreak)
                )
            }
        } else {
            dao.upsertQuestionMistake(
                existing.copy(
                    consecutiveCorrect = 0,
                    errorCount = existing.errorCount + 1,
                    lastMissedAtMillis = now
                )
            )
        }
    }

    override suspend fun recordMistakeTermResult(termId: String, isCorrect: Boolean) {
        val current = dao.getTermProgress(termId)?.toDomain()
        val updated = SpacedRepetitionEngine.calculateNextReview(
            termId = termId,
            current = current,
            known = isCorrect
        )
        dao.upsertTermProgress(TermProgressEntity.fromDomain(updated))
    }

    override suspend fun addCustomMarker(
        termLt: String,
        translationRu: String,
        sourceArticleNumber: String
    ): Long {
        val cleanLt = termLt.trim()
        val cleanRu = translationRu.trim()
        return dao.insertCustomMarker(
            CustomMarkerEntity(
                termLt = cleanLt,
                translationRu = cleanRu,
                sourceArticleNumber = sourceArticleNumber.trim(),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun updateCustomMarker(marker: CustomMarker) {
        dao.updateCustomMarker(
            CustomMarkerEntity.fromDomain(
                marker.copy(
                    termLt = marker.termLt.trim(),
                    translationRu = marker.translationRu.trim()
                )
            )
        )
    }

    override suspend fun deleteCustomMarker(markerId: Long) {
        dao.deleteCustomMarker(markerId)
    }

    override suspend fun saveBuiltInMarkerOverride(override: BuiltInMarkerOverride) {
        dao.upsertBuiltInMarkerOverride(
            BuiltInMarkerOverrideEntity.fromDomain(
                override.copy(
                    termLt = override.termLt.trim(),
                    translationRu = override.translationRu.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        )
    }

    override suspend fun deleteBuiltInMarker(
        builtInKey: String,
        termLt: String,
        translationRu: String
    ) {
        dao.upsertBuiltInMarkerOverride(
            BuiltInMarkerOverrideEntity(
                builtInKey = builtInKey,
                termLt = termLt.trim(),
                translationRu = translationRu.trim(),
                isDeleted = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun restoreBuiltInMarkers() {
        dao.clearBuiltInMarkerOverrides()
    }

    override suspend fun resetAllProgress() {
        dao.clearTermProgress()
        dao.clearQuestionMistakes()
        dao.clearMasteredQuestions()
        dao.clearExamAttempts()
    }
}
