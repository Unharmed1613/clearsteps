package eu.clearsteps.app.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.Fixture
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.testToday
import eu.clearsteps.app.ui.welcome.WelcomeScreen
import eu.clearsteps.app.ui.welcome.WelcomeViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WelcomeScreenTest {
    @get:Rule val rule = createComposeRule()

    private var result: Pair<Body, Int>? = null

    private fun show(units: Units = Units.METRIC) =
        rule.setEnglishContent { WelcomeScreen(units, granted = false, onAllow = {}) { body, goal -> result = body to goal } }

    private fun next() = rule.onNodeWithText("Next").performClick()
    private fun done() = rule.onNodeWithText("Done").performClick()
    private fun type(label: String, text: String) = rule.onNodeWithText(label).performTextInput(text)

    @Test fun everythingCanBeLeftOut() {
        show()
        repeat(3) { next() }
        done()
        assertEquals(Body(null, null, null) to 7000, result)
    }

    @Test fun heightAndWeightAreTaken() {
        show()
        next()
        type("Height in cm", "175")
        next()
        type("Weight in kg", "70")
        next()
        done()
        assertEquals(Body(175, 70.0, null) to 7000, result)
    }

    @Test fun feetAndInchesBecomeCentimetres() {
        show(Units.IMPERIAL)
        next()
        type("Feet", "5")
        type("Inches", "9")
        repeat(2) { next() }
        done()
        assertEquals(175, result!!.first.heightCm)
    }

    @Test fun animpossibleHeightIsSaidAndStops() {
        show()
        next()
        type("Height in cm", "1750")
        rule.onNodeWithText("Enter a height from 100 to 250 cm.", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Next").assertIsNotEnabled()
    }

    @Test fun finishingStoresBodyGoalAndThatItIsDone() = runBlocking {
        val f = Fixture()
        val model = WelcomeViewModel(f.settings, f.repository, f.sync) { testToday }
        var finished = false
        rule.runOnUiThread { model.finish(Body(175, 70.0, null), 7000) { finished = true } }
        rule.waitUntil(5_000) { finished }
        assertEquals(Body(175, 70.0, null), f.settings.body.first())
        assertEquals(listOf(DatedGoal(testToday, 7000)), f.repository.goals.first())
        assertEquals(true, f.settings.setUp.first())
        f.close()
    }
}
