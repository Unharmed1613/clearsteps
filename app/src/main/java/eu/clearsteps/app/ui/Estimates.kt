package eu.clearsteps.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.core.walkingMinutes

/** Distance, walking time and calories; what cannot be estimated is left out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Estimates(steps: Int, body: Body, units: Units) {
    val wording = Wording(LocalContext.current)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        val texts = listOfNotNull(
            body.distanceMeters(steps)?.let { wording.distanceText(it, units) },
            wording.minutesText(walkingMinutes(steps)),
            body.kilocalories(steps)?.let(wording::kilocaloriesText),
        )
        for (text in texts) Text(text, Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.titleSmall)
    }
}
