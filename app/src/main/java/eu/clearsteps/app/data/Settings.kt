package eu.clearsteps.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.Units
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** A damaged file starts over instead of crashing the app. */
val replaceDamagedSettings = ReplaceFileCorruptionHandler { emptyPreferences() }

private val HEIGHT = intPreferencesKey("height_cm")
private val WEIGHT = doublePreferencesKey("weight_kg")
private val STEP_LENGTH = doublePreferencesKey("step_length_cm")
private val UNITS = stringPreferencesKey("units")
private val SET_UP = booleanPreferencesKey("set_up")
private val LAST_SYNC = longPreferencesKey("last_sync")
private val BACKGROUND_ASKED = booleanPreferencesKey("background_asked")

class Settings(private val store: DataStore<Preferences>, private val defaultUnits: () -> Units) {
    private fun <T> read(value: (Preferences) -> T): Flow<T> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(value)
        .distinctUntilChanged()

    val body: Flow<Body> = read { Body(it[HEIGHT], it[WEIGHT], it[STEP_LENGTH]) }
    val units: Flow<Units> = read { prefs -> Units.entries.firstOrNull { it.name == prefs[UNITS] } ?: defaultUnits() }
    val setUp: Flow<Boolean> = read { it[SET_UP] ?: false }
    val lastSync: Flow<Instant?> = read { prefs -> prefs[LAST_SYNC]?.let(Instant::ofEpochMilli) }
    val backgroundAsked: Flow<Boolean> = read { it[BACKGROUND_ASKED] ?: false }

    private suspend fun write(change: (MutablePreferences) -> Unit) {
        store.edit(change)
    }

    suspend fun setBody(body: Body) = write {
        it.put(HEIGHT, body.heightCm)
        it.put(WEIGHT, body.weightKg)
        it.put(STEP_LENGTH, body.stepLengthCm)
    }

    private fun <T> MutablePreferences.put(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else set(key, value)
    }

    suspend fun setUnits(units: Units) = write { it[UNITS] = units.name }
    suspend fun setSetUp(done: Boolean) = write { it[SET_UP] = done }
    suspend fun setLastSync(at: Instant?) = write { it.put(LAST_SYNC, at?.toEpochMilli()) }
    suspend fun setBackgroundAsked(asked: Boolean) = write { it[BACKGROUND_ASKED] = asked }
}
