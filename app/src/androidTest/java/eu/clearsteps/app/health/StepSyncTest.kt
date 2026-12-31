package eu.clearsteps.app.health

import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.Fixture
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.testDay
import eu.clearsteps.app.testToday
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StepSyncTest {
    private val f = Fixture()

    @After fun close() = f.close()

    private suspend fun stored() = f.repository.days(testToday.minusDays(100), testToday).first()

    @Test fun firstSyncReadsThirtyDays() = runBlocking {
        assertEquals(SyncResult.DONE, f.sync.sync())
        assertEquals(testToday.minusDays(29)..testToday, f.source.asked.single())
    }

    @Test fun laterSyncReadsAtLeastSevenDaysBack() = runBlocking {
        f.settings.setLastSync(f.now.toInstant())
        f.sync.sync()
        assertEquals(testToday.minusDays(7)..testToday, f.source.asked.single())
    }

    @Test fun longPauseIsCaughtUp() = runBlocking {
        f.settings.setLastSync(f.now.minusDays(40).toInstant())
        f.sync.sync()
        // A week before the last read: what was late then may have arrived since.
        assertEquals(testToday.minusDays(47)..testToday, f.source.asked.single())
    }

    @Test fun lateWatchStepsFillOldHours() = runBlocking {
        f.source.add(testDay(2, 9 to 100))
        f.sync.sync()
        f.source.add(testDay(2, 9 to 100, 10 to 300))
        f.sync.sync()
        assertEquals(listOf(testDay(2, 9 to 100, 10 to 300)), stored())
    }

    @Test fun syncingTwiceCountsOnce() = runBlocking {
        f.source.add(testDay(1, 9 to 100), testDay(0, 8 to 50))
        listOf(async { f.sync.sync() }, async { f.sync.sync() }).awaitAll()
        assertEquals(listOf(testDay(1, 9 to 100), testDay(0, 8 to 50)), stored())
    }

    @Test fun hoursGoneFromHealthConnectStay() = runBlocking {
        f.source.add(testDay(1, 9 to 100))
        f.sync.sync()
        f.source.stored.clear()
        f.sync.sync()
        assertEquals(listOf(testDay(1, 9 to 100)), stored())
    }

    @Test fun noAccessKeepsHistory() = runBlocking {
        f.source.add(testDay(1, 9 to 100))
        f.sync.sync()
        val last = f.settings.lastSync.first()
        f.source.granted = Access.DENIED
        f.now = f.now.plusHours(1)
        assertEquals(SyncResult.NO_ACCESS, f.sync.sync())
        assertEquals(listOf(testDay(1, 9 to 100)), stored())
        assertEquals(last, f.settings.lastSync.first())
    }

    @Test fun aFailureKeepsLastSync() = runBlocking {
        f.sync.sync()
        val last = f.settings.lastSync.first()
        f.source.fails = true
        f.now = f.now.plusHours(1)
        assertEquals(SyncResult.FAILED, f.sync.sync())
        assertEquals(last, f.settings.lastSync.first())
    }

    @Test fun deletingIsFinishedWhenTheScreenIsLeft() = runBlocking {
        f.repository.put(listOf(testDay(40, 9 to 100)))
        f.source.gate = CompletableDeferred()
        val running = launch { f.sync.sync() }
        f.source.reading.await()
        val delete = launch(start = CoroutineStart.UNDISPATCHED) { f.sync.deleteAndReadAgain() }
        delete.cancel()
        f.source.gate!!.complete(Unit)
        running.join()
        delete.join()
        assertEquals(emptyList<DaySteps>(), stored())
    }

    @Test fun deletingReadsThirtyDaysAgain() = runBlocking {
        f.repository.put(listOf(testDay(40, 9 to 100), testDay(3, 9 to 999)))
        f.repository.setGoal(testToday, 5000)
        f.settings.setLastSync(f.now.toInstant())
        f.source.add(testDay(3, 9 to 200))
        assertEquals(SyncResult.DONE, f.sync.deleteAndReadAgain())
        assertEquals(listOf(testDay(3, 9 to 200)), stored())
        assertEquals(listOf(DatedGoal(testToday, 5000)), f.repository.goals.first())
    }
}
