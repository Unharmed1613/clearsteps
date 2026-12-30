package eu.clearsteps.app.ui.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.data.START_GOAL
import eu.clearsteps.app.ui.Page
import eu.clearsteps.app.ui.parseGoal
import eu.clearsteps.app.ui.parseHeightCm
import eu.clearsteps.app.ui.parseHeightImperial
import eu.clearsteps.app.ui.parseWeight

private const val LAST_PAGE = 3

/** Four pages, one question each; everything but the way on can be left out. */
@Composable
fun WelcomeScreen(
    units: Units,
    granted: Boolean,
    onAllow: () -> Unit,
    onDone: (Body, Int) -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var cm by rememberSaveable { mutableStateOf("") }
    var feet by rememberSaveable { mutableStateOf("") }
    var inches by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var goal by rememberSaveable { mutableStateOf(START_GOAL.toString()) }

    val height = if (units == Units.METRIC) parseHeightCm(cm) else parseHeightImperial(feet, inches)
    val kg = parseWeight(weight, units)
    val steps = parseGoal(goal)
    val valid = when (page) {
        1 -> height.valid
        2 -> kg.valid
        3 -> steps.valid
        else -> true
    }
    BackHandler(enabled = page > 0) { page-- }

    Page(top = {}) {
        val title = listOf(R.string.welcome_access, R.string.welcome_height, R.string.welcome_weight, R.string.welcome_goal)[page]
        val reason = listOf(
            R.string.welcome_access_reason, R.string.welcome_height_reason,
            R.string.welcome_weight_reason, R.string.welcome_goal_reason,
        )[page]
        Text(
            stringResource(title),
            Modifier.padding(top = 32.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(reason), style = MaterialTheme.typography.bodyLarge)

        when (page) {
            0 -> if (granted) {
                Text(stringResource(R.string.access_granted), color = MaterialTheme.colorScheme.tertiary)
            } else {
                OutlinedButton(onClick = onAllow) { Text(stringResource(R.string.allow_access)) }
            }
            1 -> if (units == Units.METRIC) {
                NumberField(cm, { cm = it }, R.string.height_cm, height.valid, R.string.height_error_cm)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(feet, { feet = it }, R.string.height_ft, height.valid, null, Modifier.weight(1f))
                    NumberField(inches, { inches = it }, R.string.height_in, height.valid, null, Modifier.weight(1f))
                }
                if (!height.valid) ErrorText(R.string.height_error_ft)
            }
            2 -> NumberField(
                weight, { weight = it },
                if (units == Units.METRIC) R.string.weight_kg else R.string.weight_lb,
                kg.valid,
                if (units == Units.METRIC) R.string.weight_error_kg else R.string.weight_error_lb,
                decimal = true,
            )
            else -> NumberField(goal, { goal = it }, R.string.goal_steps, steps.valid, R.string.goal_error)
        }

        Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.End) {
            Button(
                onClick = {
                    if (page < LAST_PAGE) page++
                    else onDone(Body(height.value, kg.value, null), steps.value!!)
                },
                enabled = valid,
            ) { Text(stringResource(if (page < LAST_PAGE) R.string.next else R.string.done)) }
        }
    }
}

@Composable
fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: Int,
    valid: Boolean,
    error: Int?,
    modifier: Modifier = Modifier.fillMaxWidth(),
    decimal: Boolean = false,
) {
    val message = error?.let { stringResource(it) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.semantics { if (!valid && message != null) error(message) },
        label = { Text(stringResource(label)) },
        isError = !valid,
        supportingText = if (!valid && message != null) ({ Text(message) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        singleLine = true,
    )
}

@Composable
private fun ErrorText(text: Int) =
    Text(stringResource(text), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
