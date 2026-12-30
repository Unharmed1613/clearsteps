package eu.clearsteps.app.core

import java.time.LocalDate

/** The daily goal from [validFrom] on; [steps] null = off. */
data class DatedGoal(val validFrom: LocalDate, val steps: Int?)

/** Days before the first entry had the first goal. */
fun List<DatedGoal>.goalOn(day: LocalDate): Int? {
    val sorted = sortedBy { it.validFrom }
    return (sorted.lastOrNull { it.validFrom <= day } ?: sorted.firstOrNull())?.steps
}
