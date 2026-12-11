package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.BuiltInMarkerOverride
import com.example.domain.model.CustomMarker
import com.example.domain.model.ExamAttempt
import com.example.domain.model.TermProgress

@Entity(tableName = "term_progress")
data class TermProgressEntity(
    @PrimaryKey val termId: String,
    val repetitionLevel: Int,
    val nextReviewAtMillis: Long,
    val consecutiveCorrect: Int,
    val totalReviews: Int,
    val lastReviewedAtMillis: Long,
    val needsMistakeDrill: Boolean
) {
    fun toDomain(): TermProgress = TermProgress(
        termId = termId,
        repetitionLevel = repetitionLevel,
        nextReviewAtMillis = nextReviewAtMillis,
        consecutiveCorrect = consecutiveCorrect,
        totalReviews = totalReviews,
        lastReviewedAtMillis = lastReviewedAtMillis,
        needsMistakeDrill = needsMistakeDrill
    )

    companion object {
        fun fromDomain(progress: TermProgress): TermProgressEntity = TermProgressEntity(
            termId = progress.termId,
            repetitionLevel = progress.repetitionLevel,
            nextReviewAtMillis = progress.nextReviewAtMillis,
            consecutiveCorrect = progress.consecutiveCorrect,
            totalReviews = progress.totalReviews,
            lastReviewedAtMillis = progress.lastReviewedAtMillis,
            needsMistakeDrill = progress.needsMistakeDrill
        )
    }
}

@Entity(tableName = "question_mistakes")
data class QuestionMistakeEntity(
    @PrimaryKey val questionId: String,
    val consecutiveCorrect: Int,
    val errorCount: Int,
    val lastMissedAtMillis: Long
)

@Entity(tableName = "mastered_questions")
data class MasteredQuestionEntity(
    @PrimaryKey val questionId: String,
    val masteredAtMillis: Long
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val score: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val passed: Boolean,
    val missedQuestionIdsCsv: String
) {
    fun toDomain(): ExamAttempt = ExamAttempt(
        id = id,
        timestampMillis = timestampMillis,
        score = score,
        totalQuestions = totalQuestions,
        durationSeconds = durationSeconds,
        passed = passed,
        missedQuestionIds = missedQuestionIdsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    )
}

@Entity(tableName = "custom_markers")
data class CustomMarkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val termLt: String,
    val translationRu: String,
    val sourceArticleNumber: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): CustomMarker = CustomMarker(
        id = id,
        termLt = termLt,
        translationRu = translationRu,
        sourceArticleNumber = sourceArticleNumber,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(marker: CustomMarker): CustomMarkerEntity = CustomMarkerEntity(
            id = marker.id,
            termLt = marker.termLt,
            translationRu = marker.translationRu,
            sourceArticleNumber = marker.sourceArticleNumber,
            createdAtMillis = marker.createdAtMillis
        )
    }
}

@Entity(tableName = "built_in_marker_overrides")
data class BuiltInMarkerOverrideEntity(
    @PrimaryKey val builtInKey: String,
    val termLt: String,
    val translationRu: String,
    val isDeleted: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): BuiltInMarkerOverride = BuiltInMarkerOverride(
        builtInKey = builtInKey,
        termLt = termLt,
        translationRu = translationRu,
        isDeleted = isDeleted,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(override: BuiltInMarkerOverride): BuiltInMarkerOverrideEntity = BuiltInMarkerOverrideEntity(
            builtInKey = override.builtInKey,
            termLt = override.termLt,
            translationRu = override.translationRu,
            isDeleted = override.isDeleted,
            updatedAtMillis = override.updatedAtMillis
        )
    }
}
