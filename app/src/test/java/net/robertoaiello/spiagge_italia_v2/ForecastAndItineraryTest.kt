package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.remote.OpenMeteoClient
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.forDayOffset
import net.robertoaiello.spiagge_italia_v2.ui.trips.orderStopsByNearestNeighbor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ForecastAndItineraryTest {

    @Test
    fun parseWeatherResponse_extractsFiveDailyForecastsAndForDayOffset() {
        val sampleJson = """
            {
              "current": {
                "temperature_2m": 25.0,
                "weather_code": 0,
                "wind_speed_10m": 10.0
              },
              "daily": {
                "time": ["2026-07-01", "2026-07-02", "2026-07-03", "2026-07-04", "2026-07-05"],
                "weather_code": [0, 2, 61, 1, 0],
                "temperature_2m_max": [28.0, 27.0, 22.0, 26.0, 29.0],
                "temperature_2m_min": [20.0, 19.0, 17.0, 18.0, 21.0],
                "wind_speed_10m_max": [12.0, 15.0, 28.0, 14.0, 11.0],
                "uv_index_max": [8.4, 7.2, 4.0, 6.5, 9.1]
              }
            }
        """.trimIndent()

        val info = OpenMeteoClient.parseWeatherResponse(sampleJson)
        assertEquals(5, info.dailyForecasts.size)
        assertEquals(25, info.forDayOffset(0).temperatureCelsius)
        assertEquals(8.4, info.forDayOffset(0).uvIndexMax!!, 0.01)
        assertEquals(27, info.forDayOffset(1).temperatureCelsius)
        assertEquals(15, info.forDayOffset(1).windSpeedKmh)
        assertEquals(7.2, info.forDayOffset(1).uvIndexMax!!, 0.01)
        assertEquals(22, info.forDayOffset(2).temperatureCelsius)
    }

    @Test
    fun orderStopsByNearestNeighbor_avoidsBacktracking() {
        fun stubBeach(id: Int, lat: Double, lon: Double, distKm: Double) = BeachWithDistance(
            beach = Beach(
                id = id,
                regionId = 1,
                name = "B$id",
                description = "",
                latitude = lat,
                longitude = lon,
                regionName = "Sicilia",
                province = "SR",
                type = "Spiaggia",
                typeRawEn = "Beach",
                crowding = "Media",
                management = "Libera",
                managementRawEn = "Free",
                services = "",
                thumbnailAsset = "",
                isFavorite = false,
            ),
            distanceKm = distKm,
        )

        // Start closest (id=1), then id=3 is right next to id=1, then id=2 is further south
        val input = listOf(
            stubBeach(1, 37.00, 15.00, 2.0),
            stubBeach(2, 36.60, 15.00, 45.0),
            stubBeach(3, 36.95, 15.00, 7.0),
        )
        val ordered = orderStopsByNearestNeighbor(input)
        assertEquals(listOf(1, 3, 2), ordered.map { it.beach.id })
        assertTrue(ordered.size == 3)
    }
}
