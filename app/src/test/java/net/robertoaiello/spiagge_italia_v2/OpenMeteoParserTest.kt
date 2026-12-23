package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.remote.OpenMeteoClient
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoParserTest {

    @Test
    fun `parses complete Open-Meteo response`() {
        val json = """
            {
              "latitude": 42.83,
              "longitude": 13.93,
              "current": {
                "temperature_2m": 27.6,
                "relative_humidity_2m": 58,
                "apparent_temperature": 28.4,
                "is_day": 1,
                "weather_code": 0,
                "pressure_msl": 1015.8,
                "wind_speed_10m": 12.4,
                "wind_direction_10m": 135,
                "visibility": 24000.0
              },
              "daily": {
                "temperature_2m_max": [30.2],
                "temperature_2m_min": [21.1],
                "sunrise": ["2026-07-15T05:38"],
                "sunset": ["2026-07-15T20:42"]
              }
            }
        """.trimIndent()

        val info = OpenMeteoClient.parseWeatherResponse(json)
        assertEquals(28, info.temperatureCelsius)
        assertEquals(28, info.apparentTemperatureCelsius)
        assertEquals(21, info.tempMinCelsius)
        assertEquals(30, info.tempMaxCelsius)
        assertEquals(58, info.humidityPercent)
        assertEquals(1016, info.pressureHpa)
        assertEquals(12, info.windSpeedKmh)
        assertEquals("SE", info.windDirection)
        assertEquals(24.0, info.visibilityKm!!, 0.01)
        assertEquals("05:38", info.sunriseTime)
        assertEquals("20:42", info.sunsetTime)
        assertTrue(info.isDay)
        assertEquals(WeatherCategory.CLEAR, info.condition.category)
    }

    @Test
    fun `parses partial Open-Meteo response without daily block`() {
        val json = """
            {
              "current": {
                "temperature_2m": 19.2,
                "weather_code": 61
              }
            }
        """.trimIndent()

        val info = OpenMeteoClient.parseWeatherResponse(json)
        assertEquals(19, info.temperatureCelsius)
        assertNull(info.tempMinCelsius)
        assertNull(info.sunriseTime)
        assertEquals(WeatherCategory.RAIN, info.condition.category)
    }

    @Test
    fun `parses Open-Meteo Marine response`() {
        val json = """
            {
              "current": {
                "wave_height": 0.36,
                "sea_surface_temperature": 12.5,
                "wave_direction": 39,
                "wave_period": 3.25
              }
            }
        """.trimIndent()

        val marine = OpenMeteoClient.parseMarineResponse(json)!!
        assertEquals(0.36, marine.waveHeightMeters!!, 0.001)
        assertEquals(12.5, marine.seaSurfaceTempCelsius!!, 0.001)
        assertEquals("NE", marine.waveDirection)
        assertEquals(3.25, marine.wavePeriodSeconds!!, 0.001)
    }
}
