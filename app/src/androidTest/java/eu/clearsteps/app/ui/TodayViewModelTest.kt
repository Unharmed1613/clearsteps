package eu.clearsteps.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import eu.clearsteps.app.Fixture
import eu.clearsteps.app.core.Gap
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.testDay
import eu.clearsteps.app.testToday
import eu.clearsteps.app.ui.today.TodayCard
import eu.clearsteps.app.ui.today.TodayState
import eu.clearsteps.app.ui.today.TodayViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodayViewModelTest {
    private val f = Fixture()
    private var widget = false

    private val store = ViewModelStore()

    /** The models first: left running, they would read a closed database in a later test. */
    @After fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { store.clear() }
        f.close()
    }

    private fun model() = ViewModelProvider(
        store,
        viewModelFactory {
            initializer { TodayViewModel(f.sync, f.repository, f.settings, f.source, { f.now }) { widget } }
        },
    )[TodayViewModel::class.java]

    private suspend fun TodayViewModel.await(ok: (TodayState) -> Boolean) =
        withTimeout(5_000) { state.filterNotNull().first(ok) }

    /** Eight earlier days with 200 steps in every hour from 8 to 20. */
    private fun usualDays() = (1L..8L).map { testDay(it, *(8..19).map { h -> h to 200 }.toTypedArray()) }

    @Test fun tickingReadsTheSteps() = runBlocking {
        f.source.add(testDay(0, 9 to 1200))
        val model = model()
        model.tick()
        assertEquals(1200, model.await { it.steps.total != null }.steps.total)
    }

    @Test fun midnightMovesToTheNewDay() = runBlocking {
        f.now = testToday.atTime(23, 59).atZone(f.now.zone)
        f.source.add(testDay(0, 9 to 1200))
        val model = model()
        model.tick()
        model.await { it.steps.total == 1200 }
        f.now = f.now.plusMinutes(2)
        model.tick()
        val state = model.await { it.today == testToday.plusDays(1) }
        assertNull(state.steps.total)
        assertEquals(1200, state.week[5].total)
    }

    @Test fun revokedAccessShowsCardAndKeepsWeek() = runBlocking {
        f.repository.put(listOf(testDay(1, 9 to 500)))
        f.source.granted = Access.DENIED
        val model = model()
        model.tick()
        val state = model.await { it.card != null }
        assertEquals(TodayCard.NoAccess, state.card)
        assertEquals(500, state.week[5].total)
    }

    @Test fun oldAndroidIsExplainedWhileNothingIsThere() = runBlocking {
        f.source.countsItself = false
        val model = model()
        model.tick()
        assertEquals(TodayCard.OldAndroid, model.await { it.card != null }.card)
    }

    @Test fun cardAsksOnceAWidgetIsPlaced() = runBlocking {
        widget = true
        val model = model()
        model.tick()
        assertEquals(TodayCard.Widget, model.await { it.card != null }.card)
        model.notNow()
        model.await { it.card == null }
        Unit
    }

    @Test fun yesterdaysGapIsNamed() = runBlocking {
        f.repository.put(usualDays().map { if (it.day == testToday.minusDays(1)) testDay(1, 8 to 200, 18 to 200, 19 to 200) else it })
        f.repository.put(listOf(testDay(0, 8 to 200, 9 to 200, 10 to 200, 11 to 200, 12 to 200, 13 to 200)))
        val model = model()
        val state = model.await { it.card != null }
        assertEquals(TodayCard.Missing(Gap(testToday.minusDays(1), 9, 18)), state.card)
    }
}
