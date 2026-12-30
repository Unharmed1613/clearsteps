package eu.clearsteps.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class GapsTest {
    /** Eight earlier days with [perHour] steps in every hour from 8 to 20. */
    private fun usual(perHour: Int) =
        (1L..8L).map { day(wednesday.minusDays(it), *(8..19).map { h -> h to perHour }.toTypedArray()) }

    private fun gaps(today: DaySteps, perHour: Int, now: LocalDateTime) =
        findGaps(listOf(wednesday), usual(perHour) + today, now)

    private val evening = wednesday.atTime(23, 0)

    @Test fun `a gap needs six hours in which steps are usual`() {
        val today = day(wednesday, 8 to 100, 9 to 100, 18 to 100, 19 to 100, 20 to 0, 21 to 0)
        assertEquals(listOf(Gap(wednesday, 10, 18)), gaps(today, 200, evening))
    }

    @Test fun `five hours are no gap`() {
        val today = day(wednesday, 8 to 100, 9 to 100, 15 to 100, 16 to 100, 17 to 0, 18 to 0, 19 to 0, 20 to 0, 21 to 0)
        assertEquals(emptyList<Gap>(), gaps(today, 200, evening))
    }

    @Test fun `a quiet day is no gap`() =
        assertEquals(emptyList<Gap>(), gaps(day(wednesday, 8 to 10), 50, evening))

    @Test fun `the rest of today is no gap`() =
        assertEquals(emptyList<Gap>(), gaps(day(wednesday, 8 to 100, 9 to 100), 200, wednesday.atTime(11, 20)))

    @Test fun `a whole past day without data is a gap`() =
        assertEquals(listOf(Gap(wednesday, 8, 22)), gaps(day(wednesday), 200, wednesday.plusDays(1).atTime(9, 0)))

    @Test fun `without a usual day nothing is a gap`() =
        assertEquals(emptyList<Gap>(), findGaps(listOf(wednesday), emptyList(), evening))

    @Test fun `later days are not looked at`() =
        assertEquals(emptyList<Gap>(), findGaps(listOf(wednesday.plusDays(1)), usual(200), evening))
}
