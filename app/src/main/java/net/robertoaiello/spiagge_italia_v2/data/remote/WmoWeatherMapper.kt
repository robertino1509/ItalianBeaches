package net.robertoaiello.spiagge_italia_v2.data.remote

import androidx.annotation.StringRes
import net.robertoaiello.spiagge_italia_v2.R

enum class WeatherCategory {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM,
}

data class WeatherCondition(
    @StringRes val labelRes: Int,
    val category: WeatherCategory,
)

object WmoWeatherMapper {

    fun map(wmoCode: Int): WeatherCondition =
        when (wmoCode) {
            0 -> WeatherCondition(R.string.wmo_clear, WeatherCategory.CLEAR)
            1 -> WeatherCondition(R.string.wmo_mainly_clear, WeatherCategory.CLEAR)
            2 -> WeatherCondition(R.string.wmo_partly_cloudy, WeatherCategory.PARTLY_CLOUDY)
            3 -> WeatherCondition(R.string.wmo_overcast, WeatherCategory.CLOUDY)
            45, 48 -> WeatherCondition(R.string.wmo_fog, WeatherCategory.FOG)
            51, 53, 55, 56, 57 -> WeatherCondition(R.string.wmo_drizzle, WeatherCategory.RAIN)
            61, 63, 65 -> WeatherCondition(R.string.wmo_rain, WeatherCategory.RAIN)
            66, 67 -> WeatherCondition(R.string.wmo_freezing_rain, WeatherCategory.RAIN)
            71, 73, 75, 77, 85, 86 -> WeatherCondition(R.string.wmo_snow, WeatherCategory.SNOW)
            80, 81, 82 -> WeatherCondition(R.string.wmo_showers, WeatherCategory.RAIN)
            95, 96, 99 -> WeatherCondition(R.string.wmo_thunderstorm, WeatherCategory.THUNDERSTORM)
            else -> WeatherCondition(R.string.wmo_unknown, WeatherCategory.PARTLY_CLOUDY)
        }

    fun windCompassDirection(degrees: Int): String {
        val normalized = ((degrees % 360) + 360) % 360
        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return directions[index]
    }
}
