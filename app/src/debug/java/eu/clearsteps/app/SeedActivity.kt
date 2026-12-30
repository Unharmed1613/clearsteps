package eu.clearsteps.app

import android.app.Activity
import android.app.UiModeManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.InsertRecordsResponse
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.datatypes.Metadata
import android.health.connect.datatypes.StepsRecord
import android.os.Bundle
import android.os.OutcomeReceiver
import android.util.Log
import android.widget.LinearLayout
import eu.clearsteps.app.widget.StepsWidget
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.launch

/**
 * Test data for the emulator, only in the debug build:
 * `am start -n eu.clearsteps.app.debug/eu.clearsteps.app.SeedActivity --es seed grant|write|big|delete|dark|light|widget|widget-off`.
 * `grant` once, then `write`.
 */
class SeedActivity : Activity() {
    private companion object {
        const val HOST = 1
    }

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
            // The real widget in two sizes, without a place on the home screen. Once before:
            // `adb shell appwidget grantbind --package eu.clearsteps.app.debug`.
            "widget" -> showWidgets()
            "widget-off" -> {
                AppWidgetHost(this, HOST).deleteHost()
                done("widgets removed")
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

    private fun showWidgets() {
        val host = AppWidgetHost(this, HOST)
        host.deleteHost()
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, StepsWidget::class.java)
        val info = manager.installedProviders.first { it.provider == provider }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.GRAY)
            setPadding(24, 120, 24, 24)
        }
        val density = resources.displayMetrics.density
        for ((width, height) in listOf(170 to 180, 360 to 180)) {
            val id = host.allocateAppWidgetId()
            if (!manager.bindAppWidgetIdIfAllowed(id, provider)) return done("run appwidget grantbind first")
            val view = host.createView(this, id, info)
            val params = LinearLayout.LayoutParams((width * density).toInt(), (height * density).toInt())
            params.bottomMargin = 32
            column.addView(view, params)
        }
        host.startListening()
        setContentView(column)
        (application as App).scope.launch { (application as App).widgets.refresh() }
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
