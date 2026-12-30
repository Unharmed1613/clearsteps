package eu.clearsteps.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DayStepsTest {
    @Test fun `a day without hours has no total`() = assertNull(day(wednesday).total)

    @Test fun `a counted zero is a total`() = assertEquals(0, day(wednesday, 9 to 0).total)

    @Test fun `the course of the day has a point at every hour mark`() {
        val course = day(wednesday, 0 to 10, 9 to 100, 23 to 5).cumulative()
        assertEquals(25, course.size)
        assertEquals(0, course[0])
        assertEquals(10, course[1])
        assertEquals(10, course[9])
        assertEquals(110, course[10])
        assertEquals(115, course[24])
    }
}
