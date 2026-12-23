package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.location.DistanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DistanceCalculatorTest {

    @Test
    fun `distance between identical coordinates is zero`() {
        val distance = DistanceCalculator.distanceKm(42.8328, 13.9337, 42.8328, 13.9337)
        assertEquals(0.0, distance, 0.0001)
    }

    @Test
    fun `distance between Rome and Milan is approximately 477 km`() {
        val distance = DistanceCalculator.distanceKm(
            lat1 = 41.9028,
            lon1 = 12.4964,
            lat2 = 45.4642,
            lon2 = 9.1900,
        )
        assertTrue("Expected ~477 km, got $distance", distance in 470.0..485.0)
    }
}
