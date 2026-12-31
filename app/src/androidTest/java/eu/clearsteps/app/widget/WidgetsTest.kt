package eu.clearsteps.app.widget

import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.Fixture
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.testDay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetsTest {
    private val f = Fixture()
    private var ids = intArrayOf(1)
    private var shown: WidgetContent? = null
    private var job: Boolean? = null
    private var alarm: Long? = null

    private val widgets = Widgets(
        f.repository, f.settings, f.source,
        object : WidgetHost {
            override fun widgetIds() = ids
            override fun show(id: Int, content: WidgetContent) {
                shown = content
            }
        },
        job = { job = it },
        newDay = { alarm = it?.toEpochMilli() },
        clock = { f.now },
    )

    @After fun close() = f.close()

    @Test fun withoutWidgetsNoJobIsPlanned() = runBlocking {
        ids = intArrayOf()
        f.source.background = Access.GRANTED
        widgets.refresh()
        assertEquals(false, job)
        assertNull(shown)
        assertNull(alarm)
    }

    @Test fun withoutBackgroundAccessNoJobIsPlanned() = runBlocking {
        widgets.refresh()
        assertEquals(false, job)
        // Instead the widget learns of the new day, so that it can name the old one.
        assertEquals(f.now.toLocalDate().plusDays(1).atStartOfDay(f.now.zone).toInstant().toEpochMilli(), alarm)
    }

    @Test fun withoutAccessTheStateNamesItsTime() = runBlocking {
        f.source.background = Access.GRANTED
        f.source.granted = Access.DENIED
        f.settings.setLastSync(f.now.minusMinutes(5).toInstant())
        widgets.refresh()
        assertEquals(f.now.minusMinutes(5).toInstant(), shown!!.asOf!!.toInstant())
    }

    @Test fun withBackgroundAccessTheJobRuns() = runBlocking {
        f.source.background = Access.GRANTED
        f.repository.put(listOf(testDay(0, 9 to 1234)))
        widgets.refresh()
        assertEquals(true, job)
        // The job may be held back over midnight, so the widget still learns of the new day.
        assertEquals(f.now.toLocalDate().plusDays(1).atStartOfDay(f.now.zone).toInstant().toEpochMilli(), alarm)
        assertEquals(1234, shown!!.steps)
    }
}
