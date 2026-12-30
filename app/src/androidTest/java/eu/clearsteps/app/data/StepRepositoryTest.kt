package eu.clearsteps.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.Fixture
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.testDay
import eu.clearsteps.app.testToday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StepRepositoryTest {
    private val f = Fixture()

    @After fun close() = f.close()

    private suspend fun stored() = f.repository.days(testToday.minusDays(10), testToday).first()

    @Test fun putLeavesOtherHoursAlone() = runBlocking {
        f.repository.put(listOf(testDay(1, 9 to 100, 10 to 200)))
        f.repository.put(listOf(testDay(1, 10 to 250)))
        assertEquals(listOf(testDay(1, 9 to 100, 10 to 250)), stored())
    }

    @Test fun aDayWithoutRowsIsMissing() = runBlocking {
        assertNull(f.repository.firstDay.first())
        f.repository.put(listOf(testDay(3, 9 to 1), testDay(2), testDay(1, 9 to 0)))
        assertEquals(listOf(testDay(3, 9 to 1), testDay(1, 9 to 0)), stored())
        assertEquals(testToday.minusDays(3), f.repository.firstDay.first())
    }

    @Test fun aGoalSetTwiceOnADayReplaces() = runBlocking {
        f.repository.setGoal(testToday, 5000)
        f.repository.setGoal(testToday, null)
        assertEquals(listOf(DatedGoal(testToday, null)), f.repository.goals.first())
    }

    @Test fun aNewDatabaseStartsWithSevenThousand() = runBlocking {
        val name = "test-goal.db"
        f.context.deleteDatabase(name)
        val db = StepsDb.open(f.context, name) { testToday }
        assertEquals(listOf(DatedGoal(testToday, 7000)), StepRepository(db).goals.first())
        db.close()
        f.context.deleteDatabase(name)
        Unit
    }

    @Test fun replaceAllDropsWhatWasThere() = runBlocking {
        f.repository.put(listOf(testDay(5, 9 to 100)))
        f.repository.setGoal(testToday.minusDays(5), 1000)
        f.repository.replaceAll(listOf(testDay(1, 9 to 1)), listOf(DatedGoal(testToday, 9000)))
        assertEquals(listOf(testDay(1, 9 to 1)), stored())
        assertEquals(listOf(DatedGoal(testToday, 9000)), f.repository.goals.first())
    }
}
