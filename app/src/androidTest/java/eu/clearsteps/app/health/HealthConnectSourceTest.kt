package eu.clearsteps.app.health

import android.content.Context
import android.content.pm.PackageManager
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.InsertRecordsResponse
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.datatypes.Metadata
import android.health.connect.datatypes.StepsRecord
import android.os.OutcomeReceiver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Against the real Health Connect of the emulator. Writes invented steps and removes them again. */
@RunWith(AndroidJUnit4::class)
class HealthConnectSourceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(HealthConnectManager::class.java)
    private val source = HealthConnectSource(context)
    private val day = LocalDate.now().minusDays(3)

    @Before fun grantAndClear() {
        for (right in listOf("READ_STEPS", "WRITE_STEPS")) {
            val permission = "android.permission.health.$right"
            // Only when needed: the emulator has one UiAutomation, which others may hold.
            if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                InstrumentationRegistry.getInstrumentation().uiAutomation
                    .grantRuntimePermission(context.packageName, permission)
            }
        }
        deleteOwn()
    }

    @After fun deleteOwn() = runBlocking {
        // Deletes only what this app has written.
        suspendCoroutine<Unit> { done ->
            manager.deleteRecords(
                StepsRecord::class.java,
                TimeInstantRangeFilter.Builder().setStartTime(Instant.parse("2026-01-01T00:00:00Z")).setEndTime(Instant.now()).build(),
                context.mainExecutor,
                object : OutcomeReceiver<Void, HealthConnectException> {
                    override fun onResult(result: Void?) = done.resume(Unit)
                    override fun onError(error: HealthConnectException) = done.resumeWithException(error)
                },
            )
        }
    }

    private suspend fun write(start: LocalDateTime, offset: ZoneOffset, steps: Long, minutes: Long = 10) {
        val from = start.toInstant(offset)
        val record = StepsRecord.Builder(Metadata.Builder().build(), from, from.plusSeconds(minutes * 60), steps)
            .setStartZoneOffset(offset).setEndZoneOffset(offset).build()
        suspendCoroutine<Unit> { done ->
            manager.insertRecords(
                listOf(record), context.mainExecutor,
                object : OutcomeReceiver<InsertRecordsResponse, HealthConnectException> {
                    override fun onResult(result: InsertRecordsResponse) = done.resume(Unit)
                    override fun onError(error: HealthConnectException) = done.resumeWithException(error)
                },
            )
        }
    }

    private fun offsetAt(time: LocalDateTime) = ZoneId.systemDefault().rules.getOffset(time)

    @Test fun readsHourlyTotals() = runBlocking {
        val nine = day.atTime(9, 0)
        write(nine.plusMinutes(5), offsetAt(nine), 222)
        write(nine.plusMinutes(30), offsetAt(nine), 333)
        val hours = source.hours(day, day).single().hours
        assertEquals(mapOf(9 to 555), hours)
    }

    @Test fun keepsLocalDayOfAnotherZone() = runBlocking {
        write(day.atTime(23, 30), ZoneOffset.ofHours(-5), 444)
        val days = source.hours(day.minusDays(1), day.plusDays(1))
        assertEquals(listOf(day), days.map { it.day })
        assertEquals(mapOf(23 to 444), days.single().hours)
    }

    /** A day recorded in New York, on which the clock went back at home, keeps its hours. */
    @Test fun dayOfAnotherZoneKeepsItsHoursOnAClockChange() = runBlocking {
        val change = LocalDate.of(2026, 10, 25)
        write(change.atTime(9, 5), ZoneOffset.ofHours(-4), 1000)
        write(change.atTime(10, 5), ZoneOffset.ofHours(-4), 1000)
        assertEquals(mapOf(9 to 1000, 10 to 1000), source.hours(change, change).single().hours)
    }

    @Test fun dayWithClockChangeKeepsItsTotal() = runBlocking {
        val change = LocalDate.of(2026, 10, 25)
        // 02:30 exists twice that night in Berlin.
        write(change.atTime(2, 30), ZoneOffset.ofHours(2), 100)
        write(change.atTime(2, 30), ZoneOffset.ofHours(1), 200)
        write(change.atTime(12, 0), ZoneOffset.ofHours(1), 300)
        val days = source.hours(change, change)
        assertEquals(600, days.single().total)
        assertEquals(300, days.single().hours[2])
    }
}
