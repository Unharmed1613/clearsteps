package eu.clearsteps.app.core

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsualDayTest {
    private fun others(n: Long, steps: Int = 1000) = (1L..n).map { day(wednesday.minusDays(it), 9 to steps) }

    @Test fun `six days are not enough`() = assertNull(usualDay(wednesday, others(6)))

    @Test fun `four same weekdays count alone, one hike changes nothing`() {
        val same = listOf(2000, 2400, 2600, 30000).mapIndexed { i, s -> day(wednesday.minusWeeks(i + 1L), 9 to s) }
        val usual = usualDay(wednesday, others(6, 9000) + same)!!
        assertEquals(Basis.WEEKDAY, usual.basis)
        assertEquals(2500, usual.at(LocalTime.of(10, 0)))
        assertEquals(1250, usual.at(LocalTime.of(9, 30)))
    }

    @Test fun `three same weekdays fall back to all days`() {
        val same = (1L..3L).map { day(wednesday.minusWeeks(it), 9 to 5000) }
        assertEquals(Basis.ALL_DAYS, usualDay(wednesday, others(6) + same)!!.basis)
    }

    @Test fun `weekdays older than 56 days are no same weekdays`() {
        val same = listOf(7L, 14L, 21L, 63L).map { day(wednesday.minusDays(it), 9 to 5000) }
        assertEquals(Basis.ALL_DAYS, usualDay(wednesday, others(6) + same)!!.basis)
    }

    @Test fun `the eighth week back still counts`() {
        val same = listOf(7L, 14L, 21L, 56L).map { day(wednesday.minusDays(it), 9 to 5000) }
        assertEquals(Basis.WEEKDAY, usualDay(wednesday, others(6) + same)!!.basis)
    }

    @Test fun `today itself does not count`() =
        assertNull(usualDay(wednesday, others(6) + day(wednesday, 9 to 1000)))

    @Test fun `days without data do not count`() =
        assertNull(usualDay(wednesday, others(6) + day(wednesday.minusDays(7))))

    @Test fun `the last mark of the day holds until midnight`() {
        val usual = usualDay(wednesday, others(7))!!
        assertEquals(1000, usual.at(LocalTime.of(23, 59)))
        assertEquals(0, usual.at(LocalTime.MIDNIGHT))
    }

    @Test fun `the sentence rounds to hundreds`() {
        assertEquals(2500, roundForSentence(2460))
        assertEquals(0, roundForSentence(49))
    }
}
