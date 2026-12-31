package eu.clearsteps.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.Fixture
import eu.clearsteps.app.R
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.data.Backup
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.ui.settings.Notice
import eu.clearsteps.app.testToday
import eu.clearsteps.app.ui.settings.SettingsActions
import eu.clearsteps.app.ui.settings.SettingsScreen
import eu.clearsteps.app.ui.settings.SettingsState
import eu.clearsteps.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule val rule = createComposeRule()

    private var body = Body(175, 70.0, null)
    private var bodyChanges = 0
    private var goal: Int? = 7000
    private var deleted = false
    private var access = true
    private var chosen = false
    private var units by mutableStateOf(Units.METRIC)

    /** A dialog has a window of its own and so speaks the language of the device. */
    private fun dialogText(id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    private fun show() = rule.setEnglishContent {
        SettingsScreen(
            SettingsState(goal = goal, body = body, units = units, access = access, background = false, revision = 0),
            SettingsActions(
                onGoal = { goal = it },
                onBody = { body = it; bodyChanges++ },
                onUnits = { units = it },
                onDelete = { deleted = true },
                onRead = { chosen = true },
            ),
        )
    }

    @Test fun switchingUnitsKeepsTheStoredHeight() {
        show()
        rule.onNodeWithText("Height in cm").assertTextContains("175")
        rule.onNodeWithText("Miles").performScrollTo().performClick()
        rule.onNodeWithText("Feet").assertTextContains("5")
        rule.onNodeWithText("Inches").assertTextContains("9")
        rule.onNodeWithText("Kilometres").performScrollTo().performClick()
        rule.onNodeWithText("Height in cm").assertTextContains("175")
        assertEquals(0, bodyChanges)
    }

    @Test fun aNewHeightIsStoredAWrongOneNot() {
        show()
        rule.onNodeWithText("Height in cm").performTextClearance()
        rule.onNodeWithText("Height in cm").performTextInput("180")
        assertEquals(180, body.heightCm)
        rule.onNodeWithText("Height in cm").performTextInput("0")
        assertEquals(180, body.heightCm)
        rule.onNodeWithText("Enter a height from 100 to 250 cm.", useUnmergedTree = true).assertExists()
    }

    @Test fun theGoalCanBeTurnedOff() {
        show()
        rule.onNodeWithText("Daily goal").performClick()
        assertEquals(null, goal)
    }

    @Test fun deletingAsksFirst() {
        show()
        rule.onNodeWithText("Delete history").performScrollTo().performClick()
        assertEquals(false, deleted)
        rule.onNodeWithText(dialogText(R.string.delete_warning)).assertExists()
        rule.onNodeWithText(dialogText(R.string.delete)).performClick()
        assertEquals(true, deleted)
    }

    @Test fun deletingWithoutAccessSaysThatNothingComesBack() {
        access = false
        show()
        rule.onNodeWithText("Delete history").performScrollTo().performClick()
        rule.onNodeWithText(dialogText(R.string.delete_warning_no_access)).assertExists()
    }

    @Test fun deletingSaysWhenNothingCouldBeReadBack() {
        val f = Fixture()
        f.source.granted = Access.DENIED
        val backup = Backup(f.context.contentResolver, f.repository, f.settings, f.sync, {}, { testToday })
        val model = SettingsViewModel(f.settings, f.repository, f.sync, f.source, backup, { testToday }) {}
        rule.runOnUiThread { model.delete() }
        rule.waitUntil(5_000) { model.notice.value == Notice.DELETED_NOT_READ }
        f.close()
    }

    /** What reading replaces is asked once, after the file has been read. */
    @Test fun readingGoesStraightToTheFile() {
        show()
        rule.onNodeWithText("Read backup file").performScrollTo().performClick()
        assertEquals(true, chosen)
    }

    @Test fun savingWarnsThatTheFileIsOpen() {
        show()
        rule.onNodeWithText("Save backup file").performScrollTo().performClick()
        rule.onNodeWithText(dialogText(R.string.save_warning)).assertExists()
    }

    @Test fun changingTheGoalCountsFromToday() = runBlocking {
        val f = Fixture()
        f.repository.setGoal(testToday.minusDays(5), 7000)
        var refreshed = false
        val backup = Backup(f.context.contentResolver, f.repository, f.settings, f.sync, {}, { testToday })
        val model = SettingsViewModel(f.settings, f.repository, f.sync, f.source, backup, { testToday }) { refreshed = true }
        rule.runOnUiThread { model.setGoal(9000) }
        rule.waitUntil(5_000) { refreshed }
        assertEquals(
            listOf(DatedGoal(testToday.minusDays(5), 7000), DatedGoal(testToday, 9000)),
            f.repository.goals.first(),
        )
        f.close()
    }
}
