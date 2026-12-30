package eu.clearsteps.app.ui

import eu.clearsteps.app.core.Units
import org.junit.Assert.assertEquals
import org.junit.Test

class BodyInputTest {
    private fun <T> ok(value: T?) = Parsed(value, valid = true)
    private val wrong = Parsed(null, valid = false)

    @Test fun emptyIsSkippedNotWrong() {
        assertEquals(ok<Int>(null), parseHeightCm(" "))
        assertEquals(ok<Int>(null), parseHeightImperial("", ""))
        assertEquals(ok<Double>(null), parseWeight("", Units.METRIC))
        assertEquals(ok<Double>(null), parseStepLength("", Units.METRIC))
    }

    @Test fun heightWithinBounds() {
        assertEquals(ok(175), parseHeightCm("175"))
        assertEquals(ok(100), parseHeightCm("100"))
        assertEquals(wrong, parseHeightCm("1750"))
        assertEquals(wrong, parseHeightCm("99"))
        assertEquals(wrong, parseHeightCm("tall"))
    }

    @Test fun feetAndInches() {
        assertEquals(ok(175), parseHeightImperial("5", "9"))
        assertEquals(ok(183), parseHeightImperial("6", ""))
        assertEquals(wrong, parseHeightImperial("5", "12"))
        assertEquals(wrong, parseHeightImperial("", "9"))
        assertEquals(wrong, parseHeightImperial("9", "0"))
    }

    @Test fun weightInBothUnits() {
        assertEquals(ok(70.5), parseWeight("70,5", Units.METRIC))
        assertEquals(70.0, parseWeight("154.32", Units.IMPERIAL).value!!, 0.01)
        assertEquals(wrong, parseWeight("24", Units.METRIC))
        assertEquals(wrong, parseWeight("301", Units.METRIC))
    }

    @Test fun stepLengthInBothUnits() {
        assertEquals(ok(72.0), parseStepLength("72", Units.METRIC))
        assertEquals(76.2, parseStepLength("30", Units.IMPERIAL).value!!, 0.01)
        assertEquals(wrong, parseStepLength("5", Units.METRIC))
    }

    @Test fun goalWithinBounds() {
        assertEquals(ok(7000), parseGoal("7000"))
        assertEquals(wrong, parseGoal("499"))
        assertEquals(wrong, parseGoal("100001"))
        assertEquals(wrong, parseGoal(""))
    }

    @Test fun storedValuesShowInTheChosenUnit() {
        assertEquals("5" to "9", feetAndInches(175))
        assertEquals("6" to "0", feetAndInches(183))
        assertEquals("154.3", weightField(70.0, Units.IMPERIAL))
        assertEquals("70", weightField(70.0, Units.METRIC))
        assertEquals("28.3", stepLengthField(72.0, Units.IMPERIAL))
    }
}
