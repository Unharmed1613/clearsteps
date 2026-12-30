package eu.clearsteps.app.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.testDay
import eu.clearsteps.app.testToday
import eu.clearsteps.app.ui.history.HistoryScreen
import eu.clearsteps.app.ui.history.HistoryState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {
    @get:Rule val rule = createComposeRule()

    private var opened: LocalDate? = null

    private fun state(month: YearMonth = YearMonth.from(testToday), first: LocalDate = testToday.minusDays(20)) =
        HistoryState(
            month = month,
            today = testToday,
            firstDay = first,
            days = mapOf(
                testToday.minusDays(1) to testDay(1, 9 to 8000),
                testToday.minusDays(2) to testDay(2, 9 to 100),
            ),
            goals = listOf(DatedGoal(testToday.minusDays(40), 7000)),
        )

    private fun show(state: HistoryState, weekStart: DayOfWeek = DayOfWeek.MONDAY) = rule.setEnglishContent {
        HistoryScreen(state, weekStart, onDay = { opened = it }, onMonth = {}, onBack = {})
    }

    @Test fun monthMarksReachedDaysOnly() {
        show(state())
        rule.onNodeWithContentDescription("December 29, 8,000 steps, goal reached").assertExists()
        rule.onNodeWithContentDescription("December 28, 100 steps, goal not reached").assertExists()
    }

    @Test fun daysWithoutDataSaySo() {
        show(state())
        rule.onNodeWithContentDescription("December 27, no data").performScrollTo().performClick()
        assertEquals(testToday.minusDays(3), opened)
    }

    @Test fun monthsEndAtFirstDayAndToday() {
        show(state())
        rule.onNodeWithContentDescription("Next month").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Previous month").assertIsNotEnabled()
    }

    @Test fun anEarlierMonthCanBeLeft() {
        show(state(YearMonth.of(2026, 11), first = LocalDate.of(2026, 10, 15)))
        rule.onNodeWithContentDescription("Next month").assertIsEnabled()
        rule.onNodeWithContentDescription("Previous month").assertIsEnabled()
    }

    @Test fun weekStartsAsOnTheDevice() {
        show(state(), DayOfWeek.SUNDAY)
        val sunday = rule.onNodeWithText("Sun", useUnmergedTree = true).getBoundsInRoot().left
        val monday = rule.onNodeWithText("Mon", useUnmergedTree = true).getBoundsInRoot().left
        assertTrue(sunday < monday)
    }
}
