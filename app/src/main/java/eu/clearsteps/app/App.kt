package eu.clearsteps.app

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import eu.clearsteps.app.core.defaultUnits
import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.data.StepsDb
import eu.clearsteps.app.data.replaceDamagedSettings
import eu.clearsteps.app.health.HealthConnectSource
import eu.clearsteps.app.health.StepSource
import eu.clearsteps.app.health.StepSync
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.settingsStore by preferencesDataStore("settings", corruptionHandler = replaceDamagedSettings)

class App : Application() {
    /** For work that no screen and no receiver owns. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings by lazy { Settings(settingsStore) { defaultUnits(Locale.getDefault().country) } }

    val repository by lazy { StepRepository(StepsDb.open(this) { now().toLocalDate() }) }

    val source: StepSource by lazy { HealthConnectSource(this) }

    val sync by lazy { StepSync(source, repository, settings, ::now) }

    // Read anew each time, so that a new time zone counts at once.
    fun now(): ZonedDateTime = ZonedDateTime.now()
}
