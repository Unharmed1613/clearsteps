package eu.clearsteps.app.widget

import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.health.StepSource
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first

/** The home screen, as far as widgets are concerned. */
interface WidgetHost {
    fun widgetIds(): IntArray
    fun show(id: Int, content: WidgetContent)
}

/** Keeps the placed widgets in line with what is stored. */
class Widgets(
    private val repository: StepRepository,
    private val settings: Settings,
    private val source: StepSource,
    private val host: WidgetHost,
    /** Whether the reading in the background is to run. */
    private val job: (Boolean) -> Unit,
    /** When to look again because a new day has begun; null = not at all. */
    private val newDay: (Instant?) -> Unit,
    private val clock: () -> ZonedDateTime,
) {
    fun hasWidget(): Boolean = host.widgetIds().isNotEmpty()

    suspend fun refresh() {
        val ids = host.widgetIds()
        val background = source.backgroundAccess() == Access.GRANTED
        job(ids.isNotEmpty() && background)
        val now = clock()
        // Also with the job: the system may hold it back over midnight.
        newDay(
            if (ids.isEmpty()) null
            else now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant(),
        )
        if (ids.isEmpty()) return
        val lastSync = settings.lastSync.first()
        val days = repository.days(now.toLocalDate().minusDays(45), now.toLocalDate()).first()
        val reads = background && source.access() == Access.GRANTED
        val content = widgetContent(now, days, repository.goals.first(), lastSync, reads)
        for (id in ids) host.show(id, content)
    }
}
