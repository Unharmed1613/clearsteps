package eu.clearsteps.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.testDay
import eu.clearsteps.app.ui.day.DayScreen
import eu.clearsteps.app.ui.day.DayState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DayScreenTest {
    @get:Rule val rule = createComposeRule()

    private var help = false

    private fun show(state: DayState) = rule.setEnglishContent { DayScreen(state, onHelp = { help = true }, onBack = {}) }

    private fun state(vararg hours: Pair<Int, Int>) =
        testDay(1, *hours).let { DayState(it.day, it, null, null, Body(175, null, null), Units.METRIC) }

    @Test fun dayShowsLineDistanceAndTime() {
        show(state(9 to 6000))
        rule.onNodeWithText("6,000").assertExists()
        rule.onNodeWithContentDescription("Course of the day: 6,000 steps.").assertExists()
        rule.onNodeWithText("approx. 4.3 km").assertExists()
        rule.onNodeWithText("approx. 1 h 0 min").assertExists()
    }

    @Test fun dayWithoutDataOffersHelp() {
        show(state())
        rule.onNodeWithText("No data for this day").assertExists()
        rule.onNodeWithText("Missing steps?").performClick()
        assertTrue(help)
    }
}
