package eu.clearsteps.app.core

import java.time.LocalDate

/** Only hours with data are in [hours]; keys 0..23. */
data class DaySteps(val day: LocalDate, val hours: Map<Int, Int>) {
    /** Null = no data. */
    val total: Int? get() = if (hours.isEmpty()) null else hours.values.sum()

    /** The course of the day: 25 points, index = hour mark 0..24. */
    fun cumulative(): List<Int> = (0 until 24).runningFold(0) { sum, hour -> sum + (hours[hour] ?: 0) }
}
