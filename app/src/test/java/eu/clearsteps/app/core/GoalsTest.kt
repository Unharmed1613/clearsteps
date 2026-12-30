package eu.clearsteps.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalsTest {
    @Test fun `a new goal leaves earlier days alone`() {
        val goals = listOf(DatedGoal(wednesday.minusDays(9), 7000), DatedGoal(wednesday, null))
        assertEquals(7000, goals.goalOn(wednesday.minusDays(1)))
        assertEquals(7000, goals.goalOn(wednesday.minusDays(40)))
        assertNull(goals.goalOn(wednesday))
    }

    @Test fun `no entry means no goal`() = assertNull(emptyList<DatedGoal>().goalOn(wednesday))
}
