package com.example.ui.exam

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val ONE_DAY_MILLIS = 86_400_000L

/**
 * Computes whole calendar days from local today's date to [examDateUtcMillis]
 * (Material 3 DatePicker returns UTC midnight for the chosen calendar date).
 */
fun calculateDaysUntilExam(
    examDateUtcMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    localTimeZone: TimeZone = TimeZone.getDefault()
): Int {
    val localCal = Calendar.getInstance(localTimeZone).apply {
        timeInMillis = nowMillis
    }
    val todayUtcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH)
        )
    }
    val examUtcNormalized = normalizeToUtcMidnight(examDateUtcMillis)
    return ((examUtcNormalized - todayUtcCal.timeInMillis) / ONE_DAY_MILLIS).toInt()
}

fun normalizeToUtcMidnight(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return utcCal.timeInMillis
}

fun formatExamDateRu(examDateUtcMillis: Long): String {
    val formatter = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ru")).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date(normalizeToUtcMidnight(examDateUtcMillis)))
}

fun formatDaysRemainingBadgeRu(daysUntil: Int): String = when {
    daysUntil < 0 -> "Дата прошла"
    daysUntil == 0 -> "Сегодня!"
    daysUntil == 1 -> "Завтра"
    else -> "Через $daysUntil ${pluralDaysRu(daysUntil)}"
}

fun pluralDaysRu(days: Int): String {
    val abs = kotlin.math.abs(days)
    val mod100 = abs % 100
    val mod10 = abs % 10
    return when {
        mod100 in 11..14 -> "дней"
        mod10 == 1 -> "день"
        mod10 in 2..4 -> "дня"
        else -> "дней"
    }
}
