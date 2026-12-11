package com.example.domain.model

enum class TermCategory(val jsonKey: String, val labelRu: String) {
    ALL("ALL", "Все"),
    MARKERS("MARKERS", "Слова-маркеры"),
    INSTITUTIONS("INSTITUTIONS", "Органы власти"),
    NUMBERS("NUMBERS", "Цифры и сроки");

    companion object {
        fun fromJsonKey(key: String): TermCategory =
            entries.firstOrNull { it.jsonKey.equals(key, ignoreCase = true) } ?: MARKERS
    }
}

data class ExamQuestion(
    val id: String,
    val chapter: String,
    val chapterRu: String,
    val article: String,
    val questionLt: String,
    val questionRu: String,
    val optionsLt: List<String>,
    val optionsRu: List<String>,
    val correctIndex: Int,
    val explanationRu: String,
    val isRealExam: Boolean = false
)

data class LegalTerm(
    val id: String,
    val category: TermCategory,
    val termLt: String,
    val translationRu: String,
    val article: String,
    val contextLt: String,
    val contextRu: String,
    val hintRu: String
)

data class TermProgress(
    val termId: String,
    val repetitionLevel: Int,
    val nextReviewAtMillis: Long,
    val consecutiveCorrect: Int,
    val totalReviews: Int,
    val lastReviewedAtMillis: Long,
    val needsMistakeDrill: Boolean
) {
    val isMastered: Boolean get() = repetitionLevel >= 1 && !needsMistakeDrill
}

data class QuestionMistake(
    val question: ExamQuestion,
    val consecutiveCorrect: Int,
    val errorCount: Int,
    val lastMissedAtMillis: Long
)

data class TermMistake(
    val term: LegalTerm,
    val consecutiveCorrect: Int,
    val totalReviews: Int,
    val lastReviewedAtMillis: Long
)

data class ExamAttempt(
    val id: Long = 0,
    val timestampMillis: Long,
    val score: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val passed: Boolean,
    val missedQuestionIds: List<String>
)

data class OverallStats(
    val readinessPercent: Int,
    val masteredTermsCount: Int,
    val totalTermsCount: Int,
    val masteredQuestionsCount: Int,
    val totalQuestionsCount: Int,
    val examsPassedCount: Int,
    val totalExamsCount: Int,
    val averageScorePercent: Int,
    val activeMistakesCount: Int,
    val recentAttempts: List<ExamAttempt>
)

data class UserSettings(
    val translationHintEnabled: Boolean = true,
    val colorThemeId: String? = null,
    val fontFamilyId: String? = null,
    val ttsSpeechRate: Float = 0.9f,
    val ttsPitch: Float = 1.0f,
    val ttsSpeakContext: Boolean = false,
    val ttsAutoSpeakOnNewCard: Boolean = false,
    val personalExamDateMillis: Long? = null,
    val studyTimerEnabled: Boolean = false,
    val studyTimerMinutes: Int = DEFAULT_STUDY_TIMER_MINUTES
) {
    companion object {
        const val MIN_STUDY_TIMER_MINUTES = 5
        const val MAX_STUDY_TIMER_MINUTES = 60
        const val STUDY_TIMER_STEP_MINUTES = 5
        const val DEFAULT_STUDY_TIMER_MINUTES = 15

        fun normalizeStudyTimerMinutes(minutes: Int): Int {
            val coerced = minutes.coerceIn(MIN_STUDY_TIMER_MINUTES, MAX_STUDY_TIMER_MINUTES)
            return (((coerced + STUDY_TIMER_STEP_MINUTES / 2) / STUDY_TIMER_STEP_MINUTES) * STUDY_TIMER_STEP_MINUTES)
                .coerceIn(MIN_STUDY_TIMER_MINUTES, MAX_STUDY_TIMER_MINUTES)
        }
    }
}

enum class ConstitutionReadingMode(val labelRu: String) {
    PARALLEL("Параллельно"),
    LITHUANIAN("На литовском"),
    RUSSIAN("На русском")
}

data class ConstitutionReadingPosition(
    val readingMode: ConstitutionReadingMode = ConstitutionReadingMode.PARALLEL,
    val selectedSectionId: String? = null,
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0
)

data class ConstitutionArticle(
    val id: String,
    val number: String,
    val textLt: String,
    val textRu: String,
    val noteRu: String? = null
)

data class ConstitutionSection(
    val id: String,
    val roman: String,
    val shortTitleRu: String,
    val titleLt: String,
    val titleRu: String,
    val articles: List<ConstitutionArticle>
)

data class ConstitutionDocument(
    val titleLt: String,
    val titleRu: String,
    val subtitleRu: String,
    val editorialNoteRu: String,
    val sections: List<ConstitutionSection>
)

data class CustomMarker(
    val id: Long = 0,
    val termLt: String,
    val translationRu: String,
    val sourceArticleNumber: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class BuiltInMarkerOverride(
    val builtInKey: String,
    val termLt: String,
    val translationRu: String,
    val isDeleted: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

