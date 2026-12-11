package com.example.domain.spacedrepetition

import com.example.domain.model.LegalTerm
import com.example.domain.model.TermProgress

object SpacedRepetitionEngine {
    const val MASTERY_STREAK_REQUIRED = 3
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    private val intervalDaysByLevel = listOf(0L, 1L, 3L, 7L, 14L, 30L)

    fun calculateNextReview(
        termId: String,
        current: TermProgress?,
        known: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): TermProgress {
        return if (known) {
            val prevLevel = current?.repetitionLevel ?: 0
            val nextLevel = (prevLevel + 1).coerceAtMost(intervalDaysByLevel.lastIndex)
            val nextStreak = (current?.consecutiveCorrect ?: 0) + 1
            val stillNeedsDrill = if (current?.needsMistakeDrill == true) {
                nextStreak < MASTERY_STREAK_REQUIRED
            } else {
                false
            }
            val intervalDays = intervalDaysByLevel[nextLevel]
            TermProgress(
                termId = termId,
                repetitionLevel = nextLevel,
                nextReviewAtMillis = nowMillis + intervalDays * DAY_MS,
                consecutiveCorrect = nextStreak,
                totalReviews = (current?.totalReviews ?: 0) + 1,
                lastReviewedAtMillis = nowMillis,
                needsMistakeDrill = stillNeedsDrill
            )
        } else {
            TermProgress(
                termId = termId,
                repetitionLevel = 0,
                nextReviewAtMillis = nowMillis,
                consecutiveCorrect = 0,
                totalReviews = (current?.totalReviews ?: 0) + 1,
                lastReviewedAtMillis = nowMillis,
                needsMistakeDrill = true
            )
        }
    }

    /**
     * Re-inserts the current term a few steps ahead in the active session queue
     * when the user taps "Повторить".
     */
    fun requeueCurrentTerm(
        queue: List<LegalTerm>,
        currentIndex: Int,
        stepsAhead: Int = 3
    ): List<LegalTerm> {
        if (queue.isEmpty() || currentIndex !in queue.indices) return queue
        val currentTerm = queue[currentIndex]
        val remaining = queue.drop(currentIndex + 1)
        val insertionOffset = stepsAhead.coerceAtMost(remaining.size)
        val updated = remaining.toMutableList()
        updated.add(insertionOffset, currentTerm)
        return updated
    }
}
