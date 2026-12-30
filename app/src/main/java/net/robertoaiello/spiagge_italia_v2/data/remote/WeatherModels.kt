package net.robertoaiello.spiagge_italia_v2.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenMeteoResponse(
    @SerialName("current")
    val current: CurrentWeatherDto? = null,
    @SerialName("daily")
    val daily: DailyWeatherDto? = null,
)

@Serializable
data class CurrentWeatherDto(
    @SerialName("temperature_2m")
    val temperature2m: Double? = null,
    @SerialName("relative_humidity_2m")
    val relativeHumidity2m: Int? = null,
    @SerialName("apparent_temperature")
    val apparentTemperature: Double? = null,
    @SerialName("is_day")
    val isDay: Int? = null,
    @SerialName("weather_code")
    val weatherCode: Int? = null,
    @SerialName("pressure_msl")
    val pressureMsl: Double? = null,
    @SerialName("wind_speed_10m")
    val windSpeed10m: Double? = null,
    @SerialName("wind_direction_10m")
    val windDirection10m: Int? = null,
    @SerialName("visibility")
    val visibility: Double? = null,
)

@Serializable
data class DailyWeatherDto(
    @SerialName("time")
    val time: List<String>? = null,
    @SerialName("weather_code")
    val weatherCode: List<Int>? = null,
    @SerialName("temperature_2m_max")
    val temperature2mMax: List<Double>? = null,
    @SerialName("temperature_2m_min")
    val temperature2mMin: List<Double>? = null,
    @SerialName("wind_speed_10m_max")
    val windSpeed10mMax: List<Double>? = null,
    @SerialName("uv_index_max")
    val uvIndexMax: List<Double?>? = null,
    @SerialName("sunrise")
    val sunrise: List<String>? = null,
    @SerialName("sunset")
    val sunset: List<String>? = null,
)

@Serializable
data class OpenMeteoMarineResponse(
    @SerialName("current")
    val current: CurrentMarineDto? = null,
    @SerialName("daily")
    val daily: DailyMarineDto? = null,
)

@Serializable
data class DailyMarineDto(
    @SerialName("wave_height_max")
    val waveHeightMax: List<Double?>? = null,
)

@Serializable
data class CurrentMarineDto(
    @SerialName("wave_height")
    val waveHeight: Double? = null,
    @SerialName("sea_surface_temperature")
    val seaSurfaceTemperature: Double? = null,
    @SerialName("wave_direction")
    val waveDirection: Int? = null,
    @SerialName("wave_period")
    val wavePeriod: Double? = null,
)
