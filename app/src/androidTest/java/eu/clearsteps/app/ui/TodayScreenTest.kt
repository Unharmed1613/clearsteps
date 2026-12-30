package eu.clearsteps.app.ui

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.testDay
import eu.clearsteps.app.testToday
import eu.clearsteps.app.ui.today.TodayActions
import eu.clearsteps.app.ui.today.TodayCard
import eu.clearsteps.app.ui.today.TodayScreen
import eu.clearsteps.app.ui.today.TodayState
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodayScreenTest {
    @get:Rule val rule = createComposeRule()

    private var opened: LocalDate? = null

    private fun state(
        today: DaySteps = testDay(0, 9 to 6240),
        body: Body = Body(175, 70.0, null),
        goal: Int? = 7000,
        card: TodayCard? = null,
    ) = TodayState(
        today = testToday,
        time = LocalTime.of(14, 5),
        steps = today,
        usual = null,
        week = (6L downTo 1L).map { testDay(it, 9 to 8000) } + today,
        goals = listOf(DatedGoal(testToday.minusDays(30), goal)),
        body = body,
        units = Units.METRIC,
        card = card,
    )

    private fun show(state: TodayState) =
        rule.setEnglishContent { TodayScreen(state, TodayActions(onDay = { opened = it })) }

    @Test fun showsNumberSentenceAndEstimates() {
        show(state())
        rule.onNodeWithText("6,240").assertExists()
        rule.onNodeWithText("After 7 days you will see your usual day here.").assertExists()
        rule.onNodeWithText("approx. 4.5 km").assertExists()
        rule.onNodeWithText("approx. 1 h 2 min").assertExists()
        rule.onNodeWithText("approx. 218 kcal").assertExists()
    }

    @Test fun noDataIsNotZero() {
        show(state(today = testDay(0)))
        rule.onNodeWithText("No data yet today").assertExists()
        rule.onNodeWithText("0").assertDoesNotExist()
        rule.onNodeWithText("approx.", substring = true).assertDoesNotExist()
    }

    @Test fun withoutWeightNoCalories() {
        show(state(body = Body(175, null, null)))
        rule.onNodeWithText("approx. 4.5 km").assertExists()
        rule.onNodeWithText("kcal", substring = true).assertDoesNotExist()
    }

    @Test fun cardsSayWhatIsMissing() {
        show(state(card = TodayCard.NoAccess))
        rule.onNodeWithText("Allow access").assertHasClickAction()
        rule.onNodeWithContentDescription("Tuesday, 8,000 steps, goal reached").assertExists()
    }

    @Test fun oldAndroidIsExplained() {
        show(state(today = testDay(0), card = TodayCard.OldAndroid))
        rule.onNodeWithText("system update", substring = true).assertExists()
    }

    @Test fun tappingABarOpensThatDay() {
        show(state())
        rule.onNodeWithContentDescription("Tuesday, 8,000 steps, goal reached").performScrollTo().performClick()
        assertEquals(testToday.minusDays(1), opened)
    }

    @Test fun theGoalLineShowsWithAGoal() {
        show(state())
        rule.onNodeWithTag("goalLine", useUnmergedTree = true).assertExists()
    }

    @Test fun goalOffHidesTheLine() {
        show(state(goal = null))
        rule.onNodeWithTag("goalLine", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("Tuesday, 8,000 steps").assertExists()
    }
}
