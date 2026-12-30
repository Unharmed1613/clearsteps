package eu.clearsteps.app.health

import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SyncResult { DONE, NO_ACCESS, FAILED }

/** Health Connect hands out at most 30 days at the first read. */
private const val FIRST_DAYS = 30L

/** Read again every time, as watches deliver late. */
private const val AGAIN_DAYS = 7L

/** Copies the hourly steps from Health Connect into the own history. */
class StepSync(
    private val source: StepSource,
    private val repository: StepRepository,
    private val settings: Settings,
    private val clock: () -> ZonedDateTime,
    /** Runs after every attempt, so that what is outside of the screens follows. */
    private val after: suspend () -> Unit = {},
) {
    private val mutex = Mutex()

    suspend fun sync(): SyncResult = mutex.withLock { read().also { after() } }

    suspend fun deleteAndReadAgain(): SyncResult = mutex.withLock {
        repository.deleteHistory()
        settings.setLastSync(null)
        read().also { after() }
    }

    private suspend fun read(): SyncResult {
        if (source.access() != Access.GRANTED) return SyncResult.NO_ACCESS
        val now = clock()
        val today = now.toLocalDate()
        val last = settings.lastSync.first()?.atZone(now.zone)?.toLocalDate()
        val from = if (last == null) today.minusDays(FIRST_DAYS - 1) else minOf(last, today.minusDays(AGAIN_DAYS))
        val days = try {
            source.hours(from, today)
        } catch (e: StepSourceException) {
            return SyncResult.FAILED
        }
        repository.put(days)
        // Only now: after a failure the next run reads the same days again.
        settings.setLastSync(now.toInstant())
        return SyncResult.DONE
    }
}
