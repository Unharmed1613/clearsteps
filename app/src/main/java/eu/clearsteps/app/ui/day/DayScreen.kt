package eu.clearsteps.app.ui.day

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.ui.BackBar
import eu.clearsteps.app.ui.DayLine
import eu.clearsteps.app.ui.Estimates
import eu.clearsteps.app.ui.Page
import eu.clearsteps.app.ui.Wording
import eu.clearsteps.app.ui.longDate

@Composable
fun DayScreen(state: DayState, onHelp: () -> Unit, onBack: () -> Unit) {
    val wording = Wording(LocalContext.current)
    Page(top = { BackBar(longDate(state.day, wording.locale), onBack) }) {
        val total = state.steps.total
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (total == null) {
                Text(
                    stringResource(R.string.no_data_day),
                    Modifier.padding(vertical = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                OutlinedButton(onClick = onHelp) { Text(stringResource(R.string.missing_steps)) }
            } else {
                Text(wording.number(total), style = MaterialTheme.typography.displayMedium, maxLines = 1, softWrap = false)
                Text(
                    pluralStringResource(R.plurals.steps_unit, total),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (total != null) {
            DayLine(state.steps, state.usual, state.until)
            Estimates(total, state.body, state.units)
        }
    }
}
