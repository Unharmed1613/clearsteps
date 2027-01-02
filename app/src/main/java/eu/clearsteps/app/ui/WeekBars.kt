package eu.clearsteps.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.goalOn
import java.time.LocalDate
import java.time.format.TextStyle

private val BAR_HEIGHT = 112.dp

/** "Wednesday, 6,240 steps, goal not reached". */
fun dayDescription(context: android.content.Context, day: String, steps: Int?, goal: Int?): String {
    val wording = Wording(context)
    if (steps == null) return context.getString(R.string.day_without_data, day)
    val text = context.getString(R.string.day_with_steps, day, wording.stepsText(steps))
    if (goal == null) return text
    return context.getString(if (steps >= goal) R.string.day_reached else R.string.day_missed, text)
}

/** Seven days as bars, with the line of today's goal. */
@Composable
fun WeekBars(days: List<DaySteps>, goals: List<DatedGoal>, today: LocalDate, onDay: (LocalDate) -> Unit) {
    val context = LocalContext.current
    val locale = Wording(context).locale
    val goal = goals.goalOn(today)
    val top = maxOf(goal ?: 0, days.maxOfOrNull { it.total ?: 0 } ?: 0, 1)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val names = weekdayStyle(locale, with(LocalDensity.current) { ((maxWidth - 6.dp * 6) / 7).roundToPx() })
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (day in days) {
                val total = day.total
                val own = goals.goalOn(day.day)
                val reached = total != null && own != null && total >= own
                val description = dayDescription(
                    context, day.day.dayOfWeek.getDisplayName(TextStyle.FULL, locale), total, own,
                )
                Column(
                    Modifier.weight(1f).heightIn(min = 48.dp)
                        .clickable { onDay(day.day) }
                        .clearAndSetSemantics {
                            contentDescription = description
                            role = Role.Button
                            onClick { onDay(day.day); true }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth().height(BAR_HEIGHT), contentAlignment = Alignment.BottomCenter) {
                        if (total == null) {
                            Text("–", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Box(
                                Modifier.fillMaxWidth().height((BAR_HEIGHT * (total.toFloat() / top)).coerceAtLeast(2.dp))
                                    .background(
                                        if (reached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                                    ),
                            )
                        }
                    }
                    Text(
                        day.day.dayOfWeek.getDisplayName(names, locale),
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        if (goal != null) {
            Box(
                Modifier.fillMaxWidth().offset(y = BAR_HEIGHT * (1 - goal.toFloat() / top)).height(1.dp)
                    .background(MaterialTheme.colorScheme.outline)
                    .testTag("goalLine"),
            )
        }
    }
}
