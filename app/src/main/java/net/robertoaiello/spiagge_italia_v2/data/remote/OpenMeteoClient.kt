package net.robertoaiello.spiagge_italia_v2.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import net.robertoaiello.spiagge_italia_v2.domain.model.DailyForecast
import net.robertoaiello.spiagge_italia_v2.domain.model.MarineInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class OpenMeteoClient(
    private val httpClient: OkHttpClient = defaultOkHttpClient(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private data class CacheEntry(
        val weather: WeatherInfo,
        val cachedAtMs: Long,
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false,
    ): Result<WeatherInfo> = withContext(Dispatchers.IO) {
        val key = String.format(Locale.US, "%.3f,%.3f", latitude, longitude)
        val now = clockMs()
        if (!forceRefresh) {
            val cached = cache[key]
            if (cached != null && now - cached.cachedAtMs < CACHE_TTL_MS) {
                return@withContext Result.success(cached.weather)
            }
        }

        val url = BASE_URL.toHttpUrl().newBuilder()
            .addQueryParameter("latitude", String.format(Locale.US, "%.5f", latitude))
            .addQueryParameter("longitude", String.format(Locale.US, "%.5f", longitude))
            .addQueryParameter(
                "current",
                "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,pressure_msl,wind_speed_10m,wind_direction_10m,visibility",
            )
            .addQueryParameter(
                "daily",
                "weather_code,temperature_2m_max,temperature_2m_min,wind_speed_10m_max,uv_index_max,sunrise,sunset",
            )
            .addQueryParameter("timezone", "auto")
            .addQueryParameter("forecast_days", "5")
            .build()

        val request = Request.Builder().url(url).get().build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Open-Meteo HTTP ${response.code}")
                }
                val body = response.body?.string()
                    ?: throw IOException("Empty Open-Meteo response")
                val (marine, dailyWaves) = fetchMarineBestEffort(latitude, longitude)
                val baseParsed = parseWeatherResponse(body)
                val mergedDaily = baseParsed.dailyForecasts.mapIndexed { idx, day ->
                    day.copy(waveHeightMaxMeters = dailyWaves.getOrNull(idx) ?: day.waveHeightMaxMeters)
                }
                val parsed = baseParsed.copy(marine = marine, dailyForecasts = mergedDaily)
                cache[key] = CacheEntry(parsed, clockMs())
                parsed
            }
        }
    }

    private fun fetchMarineBestEffort(latitude: Double, longitude: Double): Pair<MarineInfo?, List<Double?>> {
        val url = MARINE_URL.toHttpUrl().newBuilder()
            .addQueryParameter("latitude", String.format(Locale.US, "%.5f", latitude))
            .addQueryParameter("longitude", String.format(Locale.US, "%.5f", longitude))
            .addQueryParameter("current", "wave_height,sea_surface_temperature,wave_direction,wave_period")
            .addQueryParameter("daily", "wave_height_max")
            .addQueryParameter("timezone", "auto")
            .addQueryParameter("forecast_days", "5")
            .build()
        val request = Request.Builder().url(url).get().build()
        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null to emptyList()
                val body = response.body?.string() ?: return null to emptyList()
                val dto = json.decodeFromString(OpenMeteoMarineResponse.serializer(), body)
                parseMarineResponse(body) to (dto.daily?.waveHeightMax ?: emptyList())
            }
        } catch (_: Exception) {
            null to emptyList()
        }
    }

    companion object {
        private const val BASE_URL = "https://api.open-meteo.com/v1/forecast"
        private const val MARINE_URL = "https://marine-api.open-meteo.com/v1/marine"
        private const val CACHE_TTL_MS = 15 * 60 * 1000L

        private val json = Json {
            ignoreUnknownKeys = true
        }

        fun defaultOkHttpClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

        fun parseWeatherResponse(rawJson: String): WeatherInfo {
            val dto = json.decodeFromString(OpenMeteoResponse.serializer(), rawJson)
            val current = dto.current
                ?: throw IllegalStateException("Missing current weather block")

            val wmoCode = current.weatherCode ?: -1
            val condition = WmoWeatherMapper.map(wmoCode)

            val temp = current.temperature2m?.roundToInt()
                ?: throw IllegalStateException("Missing temperature_2m")

            val daily = dto.daily
            val tempMin = daily?.temperature2mMin?.firstOrNull()?.roundToInt()
            val tempMax = daily?.temperature2mMax?.firstOrNull()?.roundToInt()
            val sunrise = daily?.sunrise?.firstOrNull()?.extractHourMinute()
            val sunset = daily?.sunset?.firstOrNull()?.extractHourMinute()

            val maxList = daily?.temperature2mMax.orEmpty()
            val minList = daily?.temperature2mMin.orEmpty()
            val codeList = daily?.weatherCode.orEmpty()
            val windList = daily?.windSpeed10mMax.orEmpty()
            val uvList = daily?.uvIndexMax.orEmpty()
            val timeList = daily?.time.orEmpty()
            val dailyForecasts = maxList.indices.take(5).map { idx ->
                DailyForecast(
                    dateIso = timeList.getOrNull(idx).orEmpty(),
                    condition = WmoWeatherMapper.map(codeList.getOrNull(idx) ?: wmoCode),
                    tempMinCelsius = minList.getOrNull(idx)?.roundToInt(),
                    tempMaxCelsius = maxList[idx].roundToInt(),
                    windSpeedMaxKmh = windList.getOrNull(idx)?.roundToInt(),
                    uvIndexMax = uvList.getOrNull(idx),
                )
            }

            return WeatherInfo(
                temperatureCelsius = temp,
                apparentTemperatureCelsius = current.apparentTemperature?.roundToInt(),
                tempMinCelsius = tempMin,
                tempMaxCelsius = tempMax,
                humidityPercent = current.relativeHumidity2m,
                pressureHpa = current.pressureMsl?.roundToInt(),
                windSpeedKmh = current.windSpeed10m?.roundToInt(),
                windDirection = current.windDirection10m?.let { WmoWeatherMapper.windCompassDirection(it) },
                visibilityKm = current.visibility?.let { it / 1000.0 },
                sunriseTime = sunrise,
                sunsetTime = sunset,
                isDay = (current.isDay ?: 1) == 1,
                condition = condition,
                dailyForecasts = dailyForecasts,
                uvIndexMax = uvList.firstOrNull(),
            )
        }

        fun parseMarineResponse(rawJson: String): MarineInfo? {
            val dto = json.decodeFromString(OpenMeteoMarineResponse.serializer(), rawJson)
            val current = dto.current ?: return null
            if (current.waveHeight == null && current.seaSurfaceTemperature == null) return null
            return MarineInfo(
                waveHeightMeters = current.waveHeight,
                seaSurfaceTempCelsius = current.seaSurfaceTemperature,
                waveDirection = current.waveDirection?.let { WmoWeatherMapper.windCompassDirection(it) },
                wavePeriodSeconds = current.wavePeriod,
            )
        }

        private fun String.extractHourMinute(): String? {
            val timePart = substringAfter("T", missingDelimiterValue = "")
            return if (timePart.length >= 5) timePart.take(5) else null
        }
    }
}
