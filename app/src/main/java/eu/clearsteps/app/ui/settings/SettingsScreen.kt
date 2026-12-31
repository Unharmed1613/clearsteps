package eu.clearsteps.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.data.START_GOAL
import eu.clearsteps.app.ui.BackBar
import eu.clearsteps.app.ui.Page
import eu.clearsteps.app.ui.SectionHeading
import eu.clearsteps.app.ui.feetAndInches
import eu.clearsteps.app.ui.parseGoal
import eu.clearsteps.app.ui.parseHeightCm
import eu.clearsteps.app.ui.parseHeightImperial
import eu.clearsteps.app.ui.parseStepLength
import eu.clearsteps.app.ui.parseWeight
import eu.clearsteps.app.ui.stepLengthField
import eu.clearsteps.app.ui.weightField
import eu.clearsteps.app.ui.welcome.NumberField

class SettingsActions(
    val onBack: () -> Unit = {},
    val onGoal: (Int?) -> Unit = {},
    val onBody: (Body) -> Unit = {},
    val onUnits: (Units) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRead: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onHealthConnect: () -> Unit = {},
    val onPermissions: () -> Unit = {},
    val onHelp: () -> Unit = {},
)

private enum class Ask { SAVE, READ, DELETE }

@Composable
fun SettingsScreen(state: SettingsState, actions: SettingsActions) {
    var ask by rememberSaveable { mutableStateOf<Ask?>(null) }
    Page(top = { BackBar(stringResource(R.string.settings), actions.onBack) }) {
        key(state.revision) {
            Goal(state.goal, actions.onGoal)
            BodyFields(state.body, state.units, actions.onBody)
        }
        UnitChoice(state.units, actions.onUnits)

        SectionHeading(stringResource(R.string.backup))
        OutlinedButton(onClick = { ask = Ask.SAVE }) { Text(stringResource(R.string.save_backup)) }
        OutlinedButton(onClick = { ask = Ask.READ }) { Text(stringResource(R.string.read_backup)) }
        OutlinedButton(onClick = { ask = Ask.DELETE }) {
            Text(stringResource(R.string.delete_history), color = MaterialTheme.colorScheme.error)
        }

        SectionHeading(stringResource(R.string.permissions))
        Text(stringResource(if (state.access) R.string.steps_allowed else R.string.steps_not_allowed))
        Text(stringResource(if (state.background) R.string.background_allowed else R.string.background_not_allowed))
        OutlinedButton(onClick = actions.onPermissions) { Text(stringResource(R.string.change_permissions)) }
        TextButton(onClick = actions.onHelp) { Text(stringResource(R.string.missing_steps)) }
    }

    fun close() {
        ask = null
    }
    when (ask) {
        null -> Unit
        Ask.SAVE -> Question(R.string.save_warning, R.string.save, ::close, actions.onSave)
        Ask.READ -> Question(R.string.read_warning, R.string.choose_file, ::close, actions.onRead)
        Ask.DELETE -> Question(
            if (state.access) R.string.delete_warning else R.string.delete_warning_no_access,
            R.string.delete, ::close, actions.onDelete,
            extra = R.string.open_health_connect, onExtra = actions.onHealthConnect,
        )
    }
}

@Composable
private fun Question(
    text: Int,
    confirm: Int,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
    extra: Int? = null,
    onExtra: () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onClose,
        text = {
            Column {
                Text(stringResource(text))
                extra?.let { TextButton(onClick = onExtra) { Text(stringResource(it)) } }
            }
        },
        confirmButton = {
            TextButton(onClick = { onClose(); onConfirm() }) { Text(stringResource(confirm)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Goal(goal: Int?, onGoal: (Int?) -> Unit) {
    var text by rememberSaveable { mutableStateOf((goal ?: START_GOAL).toString()) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(goal != null, role = Role.Switch) { on -> onGoal(if (on) parseGoal(text).value ?: START_GOAL else null) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.daily_goal), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(goal != null, onCheckedChange = null)
    }
    if (goal != null) {
        NumberField(
            text,
            {
                text = it
                parseGoal(it).value?.let(onGoal)
            },
            R.string.goal_steps, parseGoal(text).valid, R.string.goal_error,
        )
    }
}

/** Saved as typed, as far as it is valid. The fields fill anew only when the units change. */
@Composable
private fun BodyFields(body: Body, units: Units, onBody: (Body) -> Unit) {
    SectionHeading(stringResource(R.string.about_you))
    key(units) {
        val imperial = units == Units.IMPERIAL
        var cm by rememberSaveable { mutableStateOf(body.heightCm?.toString().orEmpty()) }
        var feet by rememberSaveable { mutableStateOf(body.heightCm?.let { feetAndInches(it).first }.orEmpty()) }
        var inches by rememberSaveable { mutableStateOf(body.heightCm?.let { feetAndInches(it).second }.orEmpty()) }
        var weight by rememberSaveable { mutableStateOf(body.weightKg?.let { weightField(it, units) }.orEmpty()) }
        var step by rememberSaveable { mutableStateOf(body.stepLengthCm?.let { stepLengthField(it, units) }.orEmpty()) }

        val height = if (imperial) parseHeightImperial(feet, inches) else parseHeightCm(cm)
        fun saveHeight() {
            val parsed = if (imperial) parseHeightImperial(feet, inches) else parseHeightCm(cm)
            if (parsed.valid) onBody(body.copy(heightCm = parsed.value))
        }
        if (imperial) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(feet, { feet = it; saveHeight() }, R.string.height_ft, height.valid, null, Modifier.weight(1f))
                NumberField(inches, { inches = it; saveHeight() }, R.string.height_in, height.valid, null, Modifier.weight(1f))
            }
            if (!height.valid) Text(stringResource(R.string.height_error_ft), color = MaterialTheme.colorScheme.error)
        } else {
            NumberField(cm, { cm = it; saveHeight() }, R.string.height_cm, height.valid, R.string.height_error_cm)
        }
        NumberField(
            weight,
            {
                weight = it
                parseWeight(it, units).let { parsed -> if (parsed.valid) onBody(body.copy(weightKg = parsed.value)) }
            },
            if (imperial) R.string.weight_lb else R.string.weight_kg,
            parseWeight(weight, units).valid,
            if (imperial) R.string.weight_error_lb else R.string.weight_error_kg,
            decimal = true,
        )
        NumberField(
            step,
            {
                step = it
                parseStepLength(it, units).let { parsed -> if (parsed.valid) onBody(body.copy(stepLengthCm = parsed.value)) }
            },
            if (imperial) R.string.step_length_in else R.string.step_length_cm,
            parseStepLength(step, units).valid,
            if (imperial) R.string.step_error_in else R.string.step_error_cm,
            decimal = true,
        )
        Text(stringResource(R.string.step_length_hint), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun UnitChoice(units: Units, onUnits: (Units) -> Unit) {
    Column(Modifier.selectableGroup()) {
        for ((value, label) in listOf(Units.METRIC to R.string.kilometres, Units.IMPERIAL to R.string.miles)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(units == value, role = Role.RadioButton) { onUnits(value) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(units == value, onClick = null)
                Text(stringResource(label), Modifier.padding(start = 12.dp))
            }
        }
    }
}
