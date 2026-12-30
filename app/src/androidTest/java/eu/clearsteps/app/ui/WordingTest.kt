package eu.clearsteps.app.ui

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.core.Basis
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.core.UsualDay
import eu.clearsteps.app.testToday
import java.time.LocalTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WordingTest {
    private fun wording(locale: Locale): Wording {
        val context: Context = ApplicationProvider.getApplicationContext()
        val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return Wording(context.createConfigurationContext(config))
    }

    private val german = wording(Locale.GERMANY)
    private val english = wording(Locale.US)

    private fun usual(steps: Int, basis: Basis) = UsualDay(List(25) { steps.toDouble() }, basis)
    private val noon = LocalTime.of(12, 0)

    private fun check(de: String, en: String, usual: UsualDay?) {
        assertEquals(de, german.usualSentence(testToday, usual, noon))
        assertEquals(en, english.usualSentence(testToday, usual, noon))
    }

    @Test fun sameWeekday() = check(
        "Mittwochs hast du um diese Zeit meist rund 2.500.",
        "On Wednesdays you usually have about 2,500 by now.",
        usual(2460, Basis.WEEKDAY),
    )

    @Test fun allDays() = check(
        "Um diese Zeit hast du meist rund 2.500.",
        "You usually have about 2,500 by now.",
        usual(2540, Basis.ALL_DAYS),
    )

    @Test fun roundedToNothing() = check(
        "Um diese Zeit hast du meist noch kaum Schritte.",
        "You usually have hardly any steps by now.",
        usual(49, Basis.WEEKDAY),
    )

    @Test fun underSevenDays() = check(
        "Nach 7 Tagen siehst du hier deinen üblichen Tag.",
        "After 7 days you will see your usual day here.",
        null,
    )

    @Test fun numbersFollowTheLanguage() {
        assertEquals("6.240 Schritte", german.stepsText(6240))
        assertEquals("1 Schritt", german.stepsText(1))
        assertEquals("6,240 steps", english.stepsText(6240))
    }

    @Test fun estimatesSayThatTheyAreOnes() {
        assertEquals("ca. 5,2 km", german.distanceText(5200.0, Units.METRIC))
        assertEquals("approx. 3.2 mi", english.distanceText(5200.0, Units.IMPERIAL))
        assertEquals("ca. 45 min", german.minutesText(45))
        assertEquals("approx. 1 h 40 min", english.minutesText(100))
        assertEquals("ca. 350 kcal", german.kilocaloriesText(350))
    }
}
