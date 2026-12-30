package eu.clearsteps.app.ui.help

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import eu.clearsteps.app.R
import eu.clearsteps.app.core.Gap
import eu.clearsteps.app.ui.BackBar
import eu.clearsteps.app.ui.HintCard
import eu.clearsteps.app.ui.Page
import eu.clearsteps.app.ui.SectionHeading
import eu.clearsteps.app.ui.Wording
import eu.clearsteps.app.ui.hourText
import eu.clearsteps.app.ui.longDate

/** The gaps of the last week, then what may be behind them. */
@Composable
fun HelpScreen(state: HelpState, is24Hour: Boolean, onAllow: () -> Unit, onHealthConnect: () -> Unit, onBack: () -> Unit) {
    Page(top = { BackBar(stringResource(R.string.missing_steps), onBack) }) {
        SectionHeading(stringResource(R.string.help_gaps))
        if (state.gaps.isEmpty()) Text(stringResource(R.string.help_no_gaps))
        for (gap in state.gaps) Text(gapText(gap, state, is24Hour), style = MaterialTheme.typography.bodyLarge)

        SectionHeading(stringResource(R.string.help_causes))
        if (!state.access) {
            HintCard(stringResource(R.string.card_no_access), stringResource(R.string.allow_access), onAllow)
        }
        Text(stringResource(R.string.help_phone))
        if (!state.countsItself) Text(stringResource(R.string.help_update))
        Text(stringResource(R.string.help_watch))
        OutlinedButton(onClick = onHealthConnect) { Text(stringResource(R.string.open_health_connect)) }
    }
}

@Composable
private fun gapText(gap: Gap, state: HelpState, is24Hour: Boolean): String {
    val locale = Wording(LocalContext.current).locale
    val from = hourText(gap.fromHour, locale, is24Hour)
    val to = hourText(gap.toHour, locale, is24Hour)
    return when (gap.day) {
        state.today -> stringResource(R.string.gap_today, from, to)
        state.today.minusDays(1) -> stringResource(R.string.gap_yesterday, from, to)
        else -> stringResource(R.string.gap_day, longDate(gap.day, locale), from, to)
    }
}
