package eu.clearsteps.app

import android.app.Activity
import android.app.UiModeManager
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.InsertRecordsResponse
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.datatypes.Metadata
import android.health.connect.datatypes.StepsRecord
import android.os.Bundle
import android.os.OutcomeReceiver
import android.util.Log
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random

/**
 * Test data for the emulator, only in the debug build:
 * `am start -n eu.clearsteps.app.debug/eu.clearsteps.app.SeedActivity --es seed grant|write|big|delete|dark|light`.
 * `grant` once, then `write`.
 */
class SeedActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = getSystemService(HealthConnectManager::class.java)
        when (intent.getStringExtra("seed")) {
            "write" -> delete(manager) { write(manager, records().chunked(500)) }
            "delete" -> delete(manager) { done("deleted") }
            // Through the dialog, which also makes this app a data source of Health Connect.
            "grant" -> requestPermissions(
                arrayOf("android.permission.health.READ_STEPS", "android.permission.health.WRITE_STEPS"), 1,
            )
            // A six-digit day, to see that the layout holds.
            "big" -> write(manager, listOf(listOf(record(Instant.now().minusSeconds(3600), 123_456))))
            // Night mode of this app only, so that others on the same emulator are not disturbed.
            "dark", "light" -> {
                val night = if (intent.getStringExtra("seed") == "dark") UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_AUTO
                getSystemService(UiModeManager::class.java).setApplicationNightMode(night)
                done("night mode set")
            }
            else -> done("say --es seed grant, write or delete")
        }
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) =
        done("answered")

    private fun record(start: Instant, steps: Long): StepsRecord {
        val offset = ZoneId.systemDefault().rules.getOffset(start)
        return StepsRecord.Builder(Metadata.Builder().build(), start, start.plusSeconds(1800), steps)
            .setStartZoneOffset(offset).setEndZoneOffset(offset).build()
    }

    /** 60 invented days up to now; five days ago without data, yesterday silent from 10 to 18. */
    private fun records(): List<StepsRecord> {
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val today = now.atZone(zone).toLocalDate()
        val random = Random(7)
        return (59L downTo 0L).filter { it != 5L }.flatMap { ago ->
            val day = today.minusDays(ago)
            (7..21).filter { ago != 1L || it !in 10..17 }.mapNotNull { hour ->
                val start = day.atTime(hour, 5).atZone(zone)
                val end = start.plusMinutes(30)
                val steps = random.nextInt(150, 900).toLong()
                if (end.toInstant() >= now) null else {
                    StepsRecord.Builder(Metadata.Builder().build(), start.toInstant(), end.toInstant(), steps)
                        .setStartZoneOffset(start.offset).setEndZoneOffset(end.offset).build()
                }
            }
        }
    }

    private fun write(manager: HealthConnectManager, chunks: List<List<StepsRecord>>) {
        if (chunks.isEmpty()) return done("written")
        manager.insertRecords(
            chunks.first(), mainExecutor,
            object : OutcomeReceiver<InsertRecordsResponse, HealthConnectException> {
                override fun onResult(result: InsertRecordsResponse) = write(manager, chunks.drop(1))
                override fun onError(error: HealthConnectException) = done("write failed: ${error.message}")
            },
        )
    }

    /** Only what this app has written. */
    private fun delete(manager: HealthConnectManager, then: () -> Unit) {
        val all = TimeInstantRangeFilter.Builder()
            .setStartTime(Instant.parse("2020-01-01T00:00:00Z")).setEndTime(Instant.now()).build()
        manager.deleteRecords(
            StepsRecord::class.java, all, mainExecutor,
            object : OutcomeReceiver<Void, HealthConnectException> {
                override fun onResult(result: Void?) = then()
                override fun onError(error: HealthConnectException) = done("delete failed: ${error.message}")
            },
        )
    }

    private fun done(message: String) {
        Log.i("Seed", message)
        finish()
    }
}
