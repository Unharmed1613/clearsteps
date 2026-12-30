package eu.clearsteps.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EstimatesTest {
    @Test fun `estimates for 10,000 steps`() {
        val body = Body(heightCm = 175, weightKg = 70.0, stepLengthCm = null)
        assertEquals(7245.0, body.distanceMeters(10_000)!!, 0.5)
        assertEquals(100, walkingMinutes(10_000))
        assertEquals(350, body.kilocalories(10_000))
        assertEquals(8000.0, body.copy(stepLengthCm = 80.0).distanceMeters(10_000)!!, 0.5)
    }

    @Test fun `nothing is guessed without height or weight`() {
        val body = Body(null, null, null)
        assertNull(body.distanceMeters(10_000))
        assertNull(body.kilocalories(10_000))
    }

    @Test fun `miles where people count in miles`() {
        for (country in listOf("US", "GB", "LR", "MM")) assertEquals(Units.IMPERIAL, defaultUnits(country))
        assertEquals(Units.METRIC, defaultUnits("DE"))
        assertEquals(Units.METRIC, defaultUnits(""))
    }
}
