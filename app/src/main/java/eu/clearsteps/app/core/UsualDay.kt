package eu.clearsteps.app.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

enum class Basis { WEEKDAY, ALL_DAYS }

/** [cumulative] has 25 points like [DaySteps.cumulative]. */
data class UsualDay(val cumulative: List<Double>, val basis: Basis) {
    fun at(time: LocalTime): Int {
        val from = cumulative[time.hour]
        val to = cumulative[time.hour + 1]
        return (from + (to - from) * time.minute / 60.0).roundToInt()
    }
}

private const val MIN_DAYS = 7
private const val MIN_WEEKDAYS = 4
private const val WEEKDAY_WINDOW = 56L

/** The median of the same weekday over 8 weeks, else of all days; only days before [day]. */
fun usualDay(day: LocalDate, history: Collection<DaySteps>): UsualDay? {
    val earlier = history.filter { it.day < day && it.total != null }
    if (earlier.size < MIN_DAYS) return null
    val same = earlier.filter {
        it.day.dayOfWeek == day.dayOfWeek && ChronoUnit.DAYS.between(it.day, day) <= WEEKDAY_WINDOW
    }
    val basis = if (same.size >= MIN_WEEKDAYS) Basis.WEEKDAY else Basis.ALL_DAYS
    val courses = (if (basis == Basis.WEEKDAY) same else earlier).map { it.cumulative() }
    return UsualDay(List(25) { mark -> median(courses.map { it[mark] }) }, basis)
}

private fun median(values: List<Int>): Double {
    val sorted = values.sorted()
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[middle].toDouble() else (sorted[middle - 1] + sorted[middle]) / 2.0
}

/** To the nearest 100. */
fun roundForSentence(steps: Int): Int = (steps + 50) / 100 * 100
