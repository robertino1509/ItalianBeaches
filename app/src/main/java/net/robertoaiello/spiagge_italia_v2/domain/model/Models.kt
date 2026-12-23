package net.robertoaiello.spiagge_italia_v2.domain.model

import net.robertoaiello.spiagge_italia_v2.data.local.BeachEntity
import net.robertoaiello.spiagge_italia_v2.data.local.RegionEntity
import net.robertoaiello.spiagge_italia_v2.data.local.RegionWithCount
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCondition
import java.util.Locale

fun isItalianLocale(locale: Locale = Locale.getDefault()): Boolean =
    locale.language.equals("it", ignoreCase = true)

data class Region(
    val id: Int,
    val name: String,
    val slug: String,
    val imageAsset: String,
    val latitude: Double,
    val longitude: Double,
    val zoom: Int,
    val beachCount: Int,
)

data class Beach(
    val id: Int,
    val regionId: Int,
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val regionName: String,
    val province: String,
    val type: String,
    val typeRawEn: String,
    val crowding: String,
    val management: String,
    val managementRawEn: String,
    val services: String,
    val thumbnailAsset: String,
    val isFavorite: Boolean,
)

data class BeachWithDistance(
    val beach: Beach,
    val distanceKm: Double?,
)

enum class BeachFilter {
    ALL,
    BEACH,
    COVE,
    CLIFF,
    FREE,
    MANAGED,
}

fun Beach.matchesFilter(filter: BeachFilter): Boolean =
    when (filter) {
        BeachFilter.ALL -> true
        BeachFilter.BEACH -> typeRawEn.contains("Beach", ignoreCase = true) ||
            typeRawEn.contains("Seafront", ignoreCase = true)
        BeachFilter.COVE -> typeRawEn.contains("Creek", ignoreCase = true)
        BeachFilter.CLIFF -> typeRawEn.contains("Reef", ignoreCase = true)
        BeachFilter.FREE -> managementRawEn.contains("Free", ignoreCase = true)
        BeachFilter.MANAGED -> managementRawEn.contains("Managed", ignoreCase = true)
    }

data class WeatherInfo(
    val temperatureCelsius: Int,
    val apparentTemperatureCelsius: Int?,
    val tempMinCelsius: Int?,
    val tempMaxCelsius: Int?,
    val humidityPercent: Int?,
    val pressureHpa: Int?,
    val windSpeedKmh: Int?,
    val windDirection: String?,
    val visibilityKm: Double?,
    val sunriseTime: String?,
    val sunsetTime: String?,
    val isDay: Boolean,
    val condition: WeatherCondition,
)

fun RegionEntity.toDomain(beachCount: Int = 0): Region =
    Region(
        id = id,
        name = name,
        slug = slug,
        imageAsset = imageAsset,
        latitude = latitude,
        longitude = longitude,
        zoom = zoom,
        beachCount = beachCount,
    )

fun RegionWithCount.toDomain(): Region = region.toDomain(beachCount = beachCount)

fun BeachEntity.toDomain(locale: Locale = Locale.getDefault()): Beach {
    val italian = isItalianLocale(locale)
    return Beach(
        id = id,
        regionId = regionId,
        name = if (italian) nameIt else nameEn,
        description = if (italian) descriptionIt else descriptionEn,
        latitude = latitude,
        longitude = longitude,
        regionName = regionName,
        province = province,
        type = if (italian) typeIt else typeEn,
        typeRawEn = typeEn,
        crowding = crowding,
        management = if (italian) managementIt else managementEn,
        managementRawEn = managementEn,
        services = if (italian) servicesIt else servicesEn,
        thumbnailAsset = thumbnailAsset,
        isFavorite = isFavorite,
    )
}
