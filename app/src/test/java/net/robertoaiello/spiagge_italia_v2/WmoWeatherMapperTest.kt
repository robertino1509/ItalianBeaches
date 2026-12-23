package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCategory
import net.robertoaiello.spiagge_italia_v2.data.remote.WmoWeatherMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class WmoWeatherMapperTest {

    @Test
    fun `maps standard WMO weather codes accurately`() {
        assertEquals(R.string.wmo_clear, WmoWeatherMapper.map(0).labelRes)
        assertEquals(WeatherCategory.CLEAR, WmoWeatherMapper.map(0).category)

        assertEquals(R.string.wmo_partly_cloudy, WmoWeatherMapper.map(2).labelRes)
        assertEquals(WeatherCategory.PARTLY_CLOUDY, WmoWeatherMapper.map(2).category)

        assertEquals(R.string.wmo_fog, WmoWeatherMapper.map(45).labelRes)
        assertEquals(R.string.wmo_rain, WmoWeatherMapper.map(63).labelRes)
        assertEquals(R.string.wmo_snow, WmoWeatherMapper.map(73).labelRes)
        assertEquals(R.string.wmo_thunderstorm, WmoWeatherMapper.map(95).labelRes)
    }

    @Test
    fun `maps unknown WMO code to safe fallback`() {
        val fallback = WmoWeatherMapper.map(999)
        assertEquals(R.string.wmo_unknown, fallback.labelRes)
        assertEquals(WeatherCategory.PARTLY_CLOUDY, fallback.category)
    }

    @Test
    fun `maps wind degrees to compass directions`() {
        assertEquals("N", WmoWeatherMapper.windCompassDirection(0))
        assertEquals("N", WmoWeatherMapper.windCompassDirection(355))
        assertEquals("E", WmoWeatherMapper.windCompassDirection(90))
        assertEquals("SW", WmoWeatherMapper.windCompassDirection(225))
    }
}
