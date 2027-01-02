package eu.clearsteps.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.core.goalOn
import eu.clearsteps.app.ui.BackBar
import eu.clearsteps.app.ui.IconAction
import eu.clearsteps.app.ui.Page
import eu.clearsteps.app.ui.Wording
import eu.clearsteps.app.ui.dayAndMonth
import eu.clearsteps.app.ui.dayDescription
import eu.clearsteps.app.ui.monthName
import eu.clearsteps.app.ui.weekdayStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

@Composable
fun HistoryScreen(
    state: HistoryState,
    weekStart: DayOfWeek,
    onDay: (LocalDate) -> Unit,
    onMonth: (YearMonth) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val locale = Wording(context).locale
    val month = state.month
    val first = state.firstDay
    Page(top = { BackBar(stringResource(R.string.history), onBack) }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction(
                R.drawable.ic_previous, stringResource(R.string.previous_month),
                enabled = first != null && month > YearMonth.from(first),
            ) { onMonth(month.minusMonths(1)) }
            Text(
                monthName(month, locale),
                Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            IconAction(
                R.drawable.ic_next, stringResource(R.string.next_month),
                enabled = month < YearMonth.from(state.today),
            ) { onMonth(month.plusMonths(1)) }
        }
        val leading = (month.atDay(1).dayOfWeek.value - weekStart.value + 7) % 7
        val cells = List(leading) { null } + (1..month.lengthOfMonth()).map(month::atDay)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BoxWithConstraints {
                val names = weekdayStyle(locale, with(LocalDensity.current) { ((maxWidth - 4.dp * 6) / 7).roundToPx() })
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0L..6L) {
                        val day = weekStart.plus(i)
                        val spoken = day.getDisplayName(TextStyle.FULL, locale)
                        Text(
                            day.getDisplayName(names, locale),
                            Modifier.weight(1f).semantics { contentDescription = spoken },
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            for (week in cells.chunked(7)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0..6) Box(Modifier.weight(1f)) { week.getOrNull(i)?.let { Day(it, state, onDay) } }
                }
            }
        }
    }
}

/** Reached days are tinted, others quiet; a day without data carries a dash. Nothing is red. */
@Composable
private fun Day(day: LocalDate, state: HistoryState, onDay: (LocalDate) -> Unit) {
    val context = LocalContext.current
    val locale = Wording(context).locale
    val number = Wording(context).number(day.dayOfMonth)
    val counted = state.firstDay != null && day >= state.firstDay && day <= state.today
    val total = state.days[day]?.total
    val goal = state.goals.goalOn(day)
    val reached = total != null && goal != null && total >= goal
    val colour = when {
        total == null -> MaterialTheme.colorScheme.surface
        reached -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val description = dayDescription(context, dayAndMonth(day, locale), total, goal)
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colour)
            .then(
                if (!counted) Modifier else Modifier.clickable { onDay(day) }.clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    onClick { onDay(day); true }
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            number,
            style = MaterialTheme.typography.bodyMedium,
            color = if (counted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
        )
        if (counted && total == null) Text("–", style = MaterialTheme.typography.labelSmall)
    }
}
