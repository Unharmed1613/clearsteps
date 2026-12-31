package eu.clearsteps.app

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.data.StepsDb
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.health.StepSource
import eu.clearsteps.app.health.StepSourceException
import eu.clearsteps.app.health.StepSync
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/** A Wednesday afternoon; all invented. */
val testToday: LocalDate = LocalDate.of(2026, 12, 30)

fun testDay(daysAgo: Long, vararg hours: Pair<Int, Int>) = DaySteps(testToday.minusDays(daysAgo), mapOf(*hours))

class FakeStepSource : StepSource {
    var granted = Access.GRANTED
    var background = Access.DENIED
    var fails = false
    override var countsItself = true
    val stored = mutableMapOf<LocalDate, DaySteps>()
    val asked = mutableListOf<ClosedRange<LocalDate>>()

    /** While set, a read waits for it; [reading] completes when one does. */
    var gate: CompletableDeferred<Unit>? = null
    val reading = CompletableDeferred<Unit>()

    fun add(vararg days: DaySteps) = days.forEach { stored[it.day] = it }

    override fun access() = granted
    override fun backgroundAccess() = background
    override suspend fun hours(from: LocalDate, toInclusive: LocalDate): List<DaySteps> {
        if (fails) throw StepSourceException(RuntimeException("test"))
        asked += from..toInclusive
        gate?.let {
            reading.complete(Unit)
            it.await()
        }
        return stored.values.filter { it.day in from..toInclusive }.sortedBy { it.day }
    }
}

/** The data layer with a database in memory and settings in a file of its own. */
class Fixture {
    val context: Context = ApplicationProvider.getApplicationContext()
    var now: ZonedDateTime = testToday.atTime(14, 5).atZone(ZoneId.of("Europe/Berlin"))
    val source = FakeStepSource()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val file = File(context.cacheDir, "test-${UUID.randomUUID()}.preferences_pb")
    val db = Room.inMemoryDatabaseBuilder(context, StepsDb::class.java).build()
    val repository = StepRepository(db)
    val settings = Settings(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })) { Units.METRIC }
    val sync = StepSync(source, repository, settings, { now })

    fun close() {
        db.close()
        scope.cancel()
        file.delete()
    }
}
