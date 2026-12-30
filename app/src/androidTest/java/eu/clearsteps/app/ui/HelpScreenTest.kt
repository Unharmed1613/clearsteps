package eu.clearsteps.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.core.Gap
import eu.clearsteps.app.testToday
import eu.clearsteps.app.ui.help.HelpScreen
import eu.clearsteps.app.ui.help.HelpState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HelpScreenTest {
    @get:Rule val rule = createComposeRule()

    private fun show(state: HelpState) = rule.setEnglishContent {
        HelpScreen(state, is24Hour = true, onAllow = {}, onHealthConnect = {}, onBack = {})
    }

    @Test fun helpNamesTheGap() {
        show(HelpState(testToday, listOf(Gap(testToday.minusDays(1), 10, 18)), access = true, countsItself = true))
        rule.onNodeWithText("Yesterday from 10:00 to 18:00").assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
        rule.onNodeWithText("system update", substring = true).assertDoesNotExist()
    }

    @Test fun missingAccessAndOldSystemAreNamed() {
        show(HelpState(testToday, emptyList(), access = false, countsItself = false))
        rule.onNodeWithText("Allow access").assertExists()
        rule.onNodeWithText("system update", substring = true).assertExists()
    }
}
