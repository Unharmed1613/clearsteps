package eu.clearsteps.app

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import eu.clearsteps.app.core.defaultUnits
import eu.clearsteps.app.data.Backup
import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.data.StepsDb
import eu.clearsteps.app.data.replaceDamagedSettings
import eu.clearsteps.app.health.HealthConnectSource
import eu.clearsteps.app.health.StepSource
import eu.clearsteps.app.health.StepSync
import eu.clearsteps.app.widget.AndroidWidgetHost
import eu.clearsteps.app.widget.WidgetJob
import eu.clearsteps.app.widget.Widgets
import eu.clearsteps.app.widget.planNewDay
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val Context.settingsStore by preferencesDataStore("settings", corruptionHandler = replaceDamagedSettings)

class App : Application() {
    /** For work that no screen and no receiver owns. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings by lazy { Settings(settingsStore) { defaultUnits(Locale.getDefault().country) } }

    val repository by lazy { StepRepository(StepsDb.open(this) { now().toLocalDate() }) }

    val source: StepSource by lazy { HealthConnectSource(this) }

    val widgets: Widgets by lazy {
        Widgets(
            repository, settings, source, AndroidWidgetHost(this),
            job = { WidgetJob.plan(this, it) }, newDay = { planNewDay(this, it) }, clock = ::now,
        )
    }

    val sync by lazy { StepSync(source, repository, settings, ::now, after = { widgets.refresh() }) }

    val backup by lazy { Backup(contentResolver, repository, settings, sync, { widgets.refresh() }) { now().toLocalDate() } }

    override fun onCreate() {
        super.onCreate()
        // Plans the job anew, which a restart of the phone has forgotten.
        scope.launch { widgets.refresh() }
    }

    // Read anew each time, so that a new time zone counts at once.
    fun now(): ZonedDateTime = ZonedDateTime.now()
}
