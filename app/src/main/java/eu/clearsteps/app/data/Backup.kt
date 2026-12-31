package eu.clearsteps.app.data

import android.content.ContentResolver
import android.net.Uri
import eu.clearsteps.app.health.StepSync
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Far more than decades of hourly values; a larger file is something else, such as a video. */
const val MAX_IMPORT_BYTES = 8 * 1024 * 1024

/** Writes everything to a file people have chosen, and reads it back. */
class Backup(
    private val resolver: ContentResolver,
    private val repository: StepRepository,
    private val settings: Settings,
    private val sync: StepSync,
    private val after: suspend () -> Unit,
    private val today: () -> LocalDate,
) {
    fun fileName(): String = "clearsteps-${today()}.json"

    /** False when the file could not be written. Finished even when the screen is left meanwhile. */
    suspend fun export(uri: Uri): Boolean = withContext(NonCancellable + Dispatchers.IO) {
        val days = repository.days(LocalDate.of(1970, 1, 1), LocalDate.of(2100, 12, 31)).first()
        val text = encodeExport(exportOf(settings.body.first(), settings.units.first(), repository.goals.first(), days))
        attempt {
            // Without the t, the end of a longer file would stay behind the new text.
            resolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }
        } != null
    }

    /** Null when the file could not be read. Changes nothing in the app. */
    suspend fun read(uri: Uri): DecodeResult? = withContext(Dispatchers.IO) {
        try {
            attempt {
                resolver.openInputStream(uri)?.use { input ->
                    input.textUpTo(MAX_IMPORT_BYTES)?.let(::decodeExport) ?: DecodeResult.NotABackup
                }
            }
        } catch (_: OutOfMemoryError) {
            DecodeResult.NotABackup
        }
    }

    /** Puts a [file] from [read] in the place of the history, the goals and the body data. */
    suspend fun import(file: ExportFile) = withContext(NonCancellable) {
        sync.exclusively {
            settings.setBody(file.body())
            settings.setUnits(file.units())
            repository.replaceAll(file.daySteps(), file.goals())
            // The next read brings what Health Connect has of the last 30 days on top.
            settings.setLastSync(null)
        }
        after()
    }

    /** Null when the file is gone or not open to this app, or its provider fails in a way of its own. */
    private inline fun <T> attempt(access: () -> T): T? = try {
        access()
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }
}

/** Null when there is more than [limit]. */
private fun InputStream.textUpTo(limit: Int): String? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (true) {
        val read = read(buffer)
        if (read < 0) return out.toString(Charsets.UTF_8.name())
        if (out.size() + read > limit) return null
        out.write(buffer, 0, read)
    }
}
