package eu.clearsteps.app.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.core.walkingMinutes
import eu.clearsteps.app.ui.DayLine
import eu.clearsteps.app.ui.HintCard
import eu.clearsteps.app.ui.IconAction
import eu.clearsteps.app.ui.Page
import eu.clearsteps.app.ui.SectionHeading
import eu.clearsteps.app.ui.WeekBars
import eu.clearsteps.app.ui.Wording
import eu.clearsteps.app.ui.longDate
import java.time.LocalDate

class TodayActions(
    val onDay: (LocalDate) -> Unit = {},
    val onHistory: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onInfo: () -> Unit = {},
    val onHelp: () -> Unit = {},
    val onAllow: () -> Unit = {},
    val onAllowBackground: () -> Unit = {},
    val onNotNow: () -> Unit = {},
)

@Composable
fun TodayScreen(state: TodayState, actions: TodayActions) {
    val wording = Wording(LocalContext.current)
    Page(
        top = {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    longDate(state.today, wording.locale),
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                IconAction(R.drawable.ic_calendar, stringResource(R.string.history), onClick = actions.onHistory)
                IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onClick = actions.onSettings)
                IconAction(R.drawable.info_page_info, stringResource(R.string.info_page_title), onClick = actions.onInfo)
            }
        },
    ) {
        Card(state.card, actions)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val total = state.steps.total
            if (total == null) {
                Text(
                    stringResource(R.string.no_data_today),
                    Modifier.padding(vertical = 16.dp),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(wording.number(total), style = MaterialTheme.typography.displayLarge, maxLines = 1, softWrap = false)
                Text(
                    pluralStringResource(R.plurals.steps_unit, total),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                wording.usualSentence(state.today, state.usual, state.time),
                Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
        DayLine(state.steps, state.usual, state.time)
        state.steps.total?.let { Estimates(it, state, wording) }
        SectionHeading(stringResource(R.string.last_seven_days))
        WeekBars(state.week, state.goals, state.today, actions.onDay)
    }
}

/** Distance, walking time and calories; what cannot be estimated is left out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Estimates(steps: Int, state: TodayState, wording: Wording) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        val texts = listOfNotNull(
            state.body.distanceMeters(steps)?.let { wording.distanceText(it, state.units) },
            wording.minutesText(walkingMinutes(steps)),
            state.body.kilocalories(steps)?.let(wording::kilocaloriesText),
        )
        for (text in texts) Text(text, Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.titleSmall)
    }
}

/** At most one, the most important first. */
@Composable
private fun Card(card: TodayCard?, actions: TodayActions) {
    when (card) {
        null -> Unit
        TodayCard.NoAccess -> HintCard(
            stringResource(R.string.card_no_access), stringResource(R.string.allow_access), actions.onAllow,
        )
        TodayCard.OldAndroid -> HintCard(
            stringResource(R.string.card_old_android), stringResource(R.string.help), actions.onHelp,
        )
        TodayCard.Widget -> HintCard(
            stringResource(R.string.card_widget), stringResource(R.string.allow), actions.onAllowBackground,
            stringResource(R.string.not_now), actions.onNotNow,
        )
        is TodayCard.Missing -> HintCard(
            stringResource(R.string.card_gap), stringResource(R.string.card_gap_action), actions.onHelp,
        )
    }
}
