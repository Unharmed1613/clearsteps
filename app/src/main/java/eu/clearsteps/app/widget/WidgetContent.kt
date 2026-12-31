package eu.clearsteps.app.widget

import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.goalOn
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** [fraction] of the height of the widest bar. */
data class Bar(val fraction: Float, val reached: Boolean, val hasData: Boolean)

/** Two rounds of the job and a little: a state older than this is not being kept current. */
private val CURRENT_FOR = Duration.ofMinutes(35)

/** [asOf] is named when the widget cannot keep itself current; null otherwise. */
data class WidgetContent(val steps: Int?, val asOf: ZonedDateTime?, val isToday: Boolean, val bars: List<Bar>)

/** The state of the last read: its day, and the seven days up to it. */
fun widgetContent(
    now: ZonedDateTime,
    days: List<DaySteps>,
    goals: List<DatedGoal>,
    lastSync: Instant?,
    background: Boolean,
): WidgetContent {
    val synced = lastSync?.atZone(now.zone)
    val day = synced?.toLocalDate() ?: now.toLocalDate()
    val isToday = day == now.toLocalDate()
    val byDay = days.associateBy { it.day }
    val week = (6L downTo 0L).map(day::minusDays)
    val totals = week.map { byDay[it]?.total }
    val top = maxOf(goals.goalOn(day) ?: 0, totals.maxOfOrNull { it ?: 0 } ?: 0, 1)
    val bars = week.zip(totals) { date, total ->
        val goal = goals.goalOn(date)
        Bar((total ?: 0).toFloat() / top, total != null && goal != null && total >= goal, total != null)
    }
    val current = background && isToday && synced != null && Duration.between(synced, now) <= CURRENT_FOR
    return WidgetContent(totals.last(), synced.takeIf { !current }, isToday, bars)
}
