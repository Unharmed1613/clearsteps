package eu.clearsteps.app.widget

import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetContentTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 12, 30)
    private val now = today.atTime(15, 0).atZone(zone)
    private val goals = listOf(DatedGoal(today.minusDays(30), 7000))

    private fun day(ago: Long, steps: Int) = DaySteps(today.minusDays(ago), mapOf(9 to steps))

    private fun content(days: List<DaySteps>, synced: java.time.ZonedDateTime?, background: Boolean) =
        widgetContent(now, days, goals, synced?.toInstant(), background)

    @Test fun withBackgroundAccessNoTimeIsShown() {
        val content = content(listOf(day(0, 5000)), now.minusMinutes(5), background = true)
        assertEquals(5000, content.steps)
        assertNull(content.asOf)
        assertTrue(content.isToday)
    }

    @Test fun withoutItTheTimeOfTheStateIsShown() {
        val content = content(listOf(day(0, 5000)), now.minusMinutes(55), background = false)
        assertEquals(now.minusMinutes(55), content.asOf)
        assertTrue(content.isToday)
    }

    @Test fun aStateTheJobShouldHaveReplacedNamesItsTime() {
        val content = content(listOf(day(0, 5000)), now.minusMinutes(40), background = true)
        assertEquals(now.minusMinutes(40), content.asOf)
    }

    @Test fun oldStateNamesItsDay() {
        val synced = today.minusDays(1).atTime(21, 40).atZone(zone)
        val content = content(listOf(day(1, 4000)), synced, background = false)
        assertEquals(4000, content.steps)
        assertEquals(synced, content.asOf)
        assertFalse(content.isToday)
    }

    @Test fun barsScaleToTheHighestOfGoalAndDays() {
        val content = content(listOf(day(1, 14_000), day(0, 7000)), now, background = true)
        assertEquals(7, content.bars.size)
        assertEquals(Bar(1f, reached = true, hasData = true), content.bars[5])
        assertEquals(Bar(0.5f, reached = true, hasData = true), content.bars[6])
        assertEquals(Bar(0f, reached = false, hasData = false), content.bars[0])
    }

    @Test fun underTheGoalTheGoalIsTheTop() {
        val content = content(listOf(day(0, 3500)), now, background = true)
        assertEquals(Bar(0.5f, reached = false, hasData = true), content.bars[6])
    }

    @Test fun noDataIsNoNumber() = assertNull(content(emptyList(), null, background = false).steps)
}
