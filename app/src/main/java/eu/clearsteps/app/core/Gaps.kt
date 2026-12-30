package eu.clearsteps.app.core

import java.time.LocalDate
import java.time.LocalDateTime

/** [toHour] is exclusive. */
data class Gap(val day: LocalDate, val fromHour: Int, val toHour: Int)

private const val FIRST_HOUR = 8
private const val END_HOUR = 22
private const val MIN_HOURS = 6
private const val MIN_USUAL_STEPS = 1000

/** Stretches without data in which the usual day has steps. Today counts up to the last full hour. */
fun findGaps(days: List<LocalDate>, history: Collection<DaySteps>, now: LocalDateTime): List<Gap> {
    val byDay = history.associateBy { it.day }
    val today = now.toLocalDate()
    return days.filter { it <= today }.flatMap { day ->
        val usual = usualDay(day, history) ?: return@flatMap emptyList()
        val hours = byDay[day]?.hours.orEmpty()
        val end = if (day == today) minOf(END_HOUR, now.hour) else END_HOUR
        val gaps = mutableListOf<Gap>()
        var from = FIRST_HOUR
        // One step past the end closes a stretch that reaches it.
        for (hour in FIRST_HOUR..end) {
            if (hour < end && hour !in hours) continue
            if (hour - from >= MIN_HOURS && usual.cumulative[hour] - usual.cumulative[from] >= MIN_USUAL_STEPS) {
                gaps += Gap(day, from, hour)
            }
            from = hour + 1
        }
        gaps
    }
}
