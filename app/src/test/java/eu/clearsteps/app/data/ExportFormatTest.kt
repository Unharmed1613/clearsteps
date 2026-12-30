package eu.clearsteps.app.data

import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.Units
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportFormatTest {
    private val day = LocalDate.of(2026, 12, 30)
    private val body = Body(175, 70.0, null)
    private val goals = listOf(DatedGoal(day.minusDays(3), 7000), DatedGoal(day, null))
    private val days = listOf(DaySteps(day.minusDays(1), mapOf(9 to 1200, 10 to 0)), DaySteps(day, mapOf(23 to 340)))

    private val text = encodeExport(exportOf(body, Units.METRIC, goals, days))

    @Test fun roundTripKeepsEverything() {
        val file = (decodeExport(text) as DecodeResult.Ok).file
        assertEquals(body, file.body())
        assertEquals(Units.METRIC, file.units())
        assertEquals(goals, file.goals())
        assertEquals(days, file.daySteps())
    }

    @Test fun aByteOrderMarkDoesNotMatter() = assertEquals(DecodeResult.Ok::class, decodeExport("\uFEFF$text")::class)

    @Test fun aLaterFormatIsTooNew() =
        assertEquals(DecodeResult.TooNew, decodeExport(text.replace("\"formatVersion\": 1", "\"formatVersion\": 2")))

    @Test fun otherFilesAreNoBackup() {
        val others = listOf(text.replace("clearsteps", "clearhabits"), "{ broken", "", "[1]", "{}", "[".repeat(100_000))
        for (other in others) assertEquals(other.take(40), DecodeResult.NotABackup, decodeExport(other))
    }

    @Test fun badValuesAreRefused() {
        val bad = listOf(
            "\"9\": 1200" to "\"24\": 1200",
            "\"9\": 1200" to "\"nine\": 1200",
            "\"9\": 1200" to "\"9\": -1",
            "\"9\": 1200" to "\"9\": 1000001",
            "2026-12-29" to "2026-02-30",
            "\"heightCm\": 175" to "\"heightCm\": 1750",
            "\"weightKg\": 70.0" to "\"weightKg\": 1.0",
            "\"units\": \"metric\"" to "\"units\": \"cubits\"",
            "\"steps\": 7000" to "\"steps\": 5",
        )
        for ((from, to) in bad) {
            assert(from in text) { from }
            assertEquals(to, DecodeResult.NotABackup, decodeExport(text.replace(from, to)))
        }
    }
}
