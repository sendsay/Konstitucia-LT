package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConstitutionDao {
    @Query("SELECT * FROM term_progress")
    fun observeTermProgress(): Flow<List<TermProgressEntity>>

    @Query("SELECT * FROM term_progress WHERE termId = :termId LIMIT 1")
    suspend fun getTermProgress(termId: String): TermProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTermProgress(entity: TermProgressEntity)

    @Query("SELECT * FROM question_mistakes ORDER BY lastMissedAtMillis DESC")
    fun observeQuestionMistakes(): Flow<List<QuestionMistakeEntity>>

    @Query("SELECT * FROM question_mistakes WHERE questionId = :questionId LIMIT 1")
    suspend fun getQuestionMistake(questionId: String): QuestionMistakeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestionMistake(entity: QuestionMistakeEntity)

    @Query("DELETE FROM question_mistakes WHERE questionId = :questionId")
    suspend fun deleteQuestionMistake(questionId: String)

    @Query("SELECT * FROM mastered_questions")
    fun observeMasteredQuestions(): Flow<List<MasteredQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMasteredQuestion(entity: MasteredQuestionEntity)

    @Query("DELETE FROM mastered_questions WHERE questionId = :questionId")
    suspend fun deleteMasteredQuestion(questionId: String)

    @Query("SELECT * FROM exam_attempts ORDER BY timestampMillis DESC")
    fun observeExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempt(entity: ExamAttemptEntity)

    @Query("SELECT * FROM custom_markers ORDER BY createdAtMillis DESC")
    fun observeCustomMarkers(): Flow<List<CustomMarkerEntity>>

    @Query("SELECT * FROM custom_markers ORDER BY createdAtMillis DESC")
    suspend fun getCustomMarkers(): List<CustomMarkerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomMarker(entity: CustomMarkerEntity): Long

    @Update
    suspend fun updateCustomMarker(entity: CustomMarkerEntity)

    @Query("DELETE FROM custom_markers WHERE id = :markerId")
    suspend fun deleteCustomMarker(markerId: Long)

    @Query("SELECT * FROM built_in_marker_overrides ORDER BY updatedAtMillis DESC")
    fun observeBuiltInMarkerOverrides(): Flow<List<BuiltInMarkerOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBuiltInMarkerOverride(entity: BuiltInMarkerOverrideEntity)

    @Query("DELETE FROM built_in_marker_overrides")
    suspend fun clearBuiltInMarkerOverrides()

    @Query("DELETE FROM term_progress")
    suspend fun clearTermProgress()

    @Query("DELETE FROM question_mistakes")
    suspend fun clearQuestionMistakes()

    @Query("DELETE FROM mastered_questions")
    suspend fun clearMasteredQuestions()

    @Query("DELETE FROM exam_attempts")
    suspend fun clearExamAttempts()
}
