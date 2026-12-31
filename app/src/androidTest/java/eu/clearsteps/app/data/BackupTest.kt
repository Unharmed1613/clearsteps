package eu.clearsteps.app.data

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.Fixture
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.testDay
import eu.clearsteps.app.testToday
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupTest {
    private val f = Fixture()
    private var refreshed = 0
    private val backup = Backup(f.context.contentResolver, f.repository, f.settings, f.sync, { refreshed++ }, { testToday })
    private val file = File(f.context.cacheDir, "test-backup.json")
    private val uri = Uri.fromFile(file)

    @After fun close() {
        file.delete()
        f.close()
    }

    private suspend fun stored() = f.repository.days(testToday.minusDays(10), testToday).first()

    @Test fun theNameCarriesTheDay() = assertEquals("clearsteps-2026-12-30.json", backup.fileName())

    @Test fun importReplacesAndAFailedReadChangesNothing() = runBlocking {
        f.repository.put(listOf(testDay(1, 9 to 500)))
        f.repository.setGoal(testToday, 8000)
        f.settings.setBody(Body(180, 80.0, null))
        f.settings.setUnits(Units.IMPERIAL)
        assertTrue(backup.export(uri))

        f.repository.put(listOf(testDay(2, 9 to 999)))
        f.settings.setBody(Body(null, null, null))
        f.settings.setLastSync(f.now.toInstant())
        backup.import((backup.read(uri) as DecodeResult.Ok).file)
        assertEquals(listOf(testDay(1, 9 to 500)), stored())
        assertEquals(listOf(DatedGoal(testToday, 8000)), f.repository.goals.first())
        assertEquals(Body(180, 80.0, null), f.settings.body.first())
        assertEquals(Units.IMPERIAL, f.settings.units.first())
        // So that the next read brings the last 30 days of Health Connect on top.
        assertNull(f.settings.lastSync.first())
        assertEquals(1, refreshed)

        file.writeText("{ broken")
        assertEquals(DecodeResult.NotABackup, backup.read(uri))
        assertNull(backup.read(Uri.fromFile(File(f.context.cacheDir, "missing.json"))))
        assertEquals(listOf(testDay(1, 9 to 500)), stored())
    }

    @Test fun importWaitsForARunningRead() = runBlocking {
        f.repository.put(listOf(testDay(1, 9 to 500)))
        assertTrue(backup.export(uri))
        val file = (backup.read(uri) as DecodeResult.Ok).file

        f.source.add(testDay(2, 9 to 999))
        f.source.gate = CompletableDeferred()
        val sync = launch { f.sync.sync() }
        f.source.reading.await()
        val import = launch { backup.import(file) }
        delay(500)
        f.source.gate!!.complete(Unit)
        joinAll(sync, import)
        assertEquals(listOf(testDay(1, 9 to 500)), stored())
        assertNull(f.settings.lastSync.first())
    }

    @Test fun aFileOver8MbIsRefused() = runBlocking {
        assertTrue(backup.export(uri))
        file.appendText(" ".repeat(MAX_IMPORT_BYTES))
        assertEquals(DecodeResult.NotABackup, backup.read(uri))
    }
}
