package eu.clearsteps.app.data

import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.Units
import java.time.DateTimeException
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

// The format is described in docs/export-format.md. It is a public contract: old files stay readable.

/** Goes up only when an older version of the app would misread the file. */
const val EXPORT_FORMAT_VERSION = 1

/** Tells the file apart from those of other apps, which may count their formats the same way. */
private const val EXPORT_APP = "clearsteps"

@Serializable
data class ExportFile(
    val app: String,
    val formatVersion: Int,
    val settings: ExportSettings,
    val goals: List<ExportGoal>,
    /** Day, then hour of the day, then steps. */
    val days: Map<String, Map<String, Int>>,
)

@Serializable
data class ExportSettings(
    val heightCm: Int? = null,
    val weightKg: Double? = null,
    val stepLengthCm: Double? = null,
    val units: String,
)

/** [steps] null = the goal was off. */
@Serializable
data class ExportGoal(val validFrom: String, val steps: Int? = null)

private val json = Json {
    prettyPrint = true
    encodeDefaults = true
    ignoreUnknownKeys = true
}

fun exportOf(body: Body, units: Units, goals: List<DatedGoal>, days: List<DaySteps>) = ExportFile(
    app = EXPORT_APP,
    formatVersion = EXPORT_FORMAT_VERSION,
    settings = ExportSettings(body.heightCm, body.weightKg, body.stepLengthCm, units.name.lowercase()),
    goals = goals.map { ExportGoal(it.validFrom.toString(), it.steps) },
    days = days.sortedBy { it.day }.associate { day ->
        day.day.toString() to day.hours.toSortedMap().mapKeys { it.key.toString() }
    },
)

fun encodeExport(file: ExportFile): String = json.encodeToString(file)

sealed interface DecodeResult {
    /** Every value has been checked. */
    data class Ok(val file: ExportFile) : DecodeResult

    /** Written by a later version of the app, in a format this one does not know. */
    data object TooNew : DecodeResult

    data object NotABackup : DecodeResult
}

fun decodeExport(text: String): DecodeResult {
    // App and version first: the rest of a later format may look different altogether.
    val root = parsed { json.parseToJsonElement(text.removePrefix("\uFEFF")) } as? JsonObject
    val app = (root?.get("app") as? JsonPrimitive)?.contentOrNull
    val version = (root?.get("formatVersion") as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
    return when {
        root == null || app != EXPORT_APP || version == null || version < 1 -> DecodeResult.NotABackup
        version > EXPORT_FORMAT_VERSION -> DecodeResult.TooNew
        else -> parsed {
            val file = json.decodeFromJsonElement<ExportFile>(root)
            file.body()
            file.units()
            file.goals()
            file.daySteps()
            DecodeResult.Ok(file)
        } ?: DecodeResult.NotABackup
    }
}

/** Null when [read] meets something that is not in the format. */
private fun <T> parsed(read: () -> T): T? = try {
    read()
} catch (_: IllegalArgumentException) { // SerializationException and NumberFormatException are ones too.
    null
} catch (_: DateTimeException) {
    null
} catch (_: StackOverflowError) { // Brackets within brackets without end.
    null
}

// The four below throw on a value outside of what the app itself would store.

fun ExportFile.body(): Body = with(settings) {
    require(heightCm == null || heightCm in 100..250) { "Height" }
    require(weightKg == null || weightKg in 25.0..300.0) { "Weight" }
    require(stepLengthCm == null || stepLengthCm in 30.0..150.0) { "Step length" }
    Body(heightCm, weightKg, stepLengthCm)
}

fun ExportFile.units(): Units =
    requireNotNull(Units.entries.firstOrNull { it.name.lowercase() == settings.units }) { "Units" }

fun ExportFile.goals(): List<DatedGoal> {
    require(goals.distinctBy { it.validFrom }.size == goals.size) { "Two goals from the same day" }
    return goals.map {
        require(it.steps == null || it.steps in 500..100_000) { "Goal" }
        DatedGoal(dayOf(it.validFrom), it.steps)
    }.sortedBy { it.validFrom }
}

fun ExportFile.daySteps(): List<DaySteps> = days.map { (day, hours) ->
    DaySteps(
        dayOf(day),
        hours.entries.associate { (hour, steps) ->
            val at = hour.toInt()
            require(at in 0..23 && steps in 0..1_000_000) { "Hour or steps" }
            at to steps
        },
    )
}.sortedBy { it.day }

private fun dayOf(text: String): LocalDate =
    LocalDate.parse(text).also { require(it.year in 1970..2100) { "Out of range: $it" } }
