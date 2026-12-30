package net.robertoaiello.spiagge_italia_v2.domain.model

import net.robertoaiello.spiagge_italia_v2.data.local.BeachEntity
import net.robertoaiello.spiagge_italia_v2.data.local.BeachVisitEntity
import net.robertoaiello.spiagge_italia_v2.data.local.RegionEntity
import net.robertoaiello.spiagge_italia_v2.data.local.RegionWithCount
import net.robertoaiello.spiagge_italia_v2.data.local.TripEntity
import net.robertoaiello.spiagge_italia_v2.data.local.TripStopEntity
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCategory
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCondition
import java.io.File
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
    val visitedCount: Int = 0,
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
    val surface: String = "",
    val wikiSummary: String = "",
    val wikiUrl: String = "",
    val coverImageUrl: String = "",
    val userRating: Int = 0,
    val userNotes: String = "",
    val isUserAdded: Boolean = false,
    val localPhotoPath: String = "",
    val isVisited: Boolean = false,
    val customCoverUrl: String = "",
    val visitedAtEpochMs: Long = 0L,
    val isUserEdited: Boolean = false,
) {
    val localPhotoPaths: List<String>
        get() = localPhotoPath.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

    val isCatalogCustomized: Boolean
        get() = !isUserAdded && (isUserEdited || customCoverUrl.isNotBlank() || localPhotoPath.isNotBlank())

    val effectiveCoverUrl: String?
        get() = when {
            customCoverUrl.isNotBlank() -> customCoverUrl
            thumbnailAsset.isBlank() -> {
                val firstLocalUri = localPhotoPaths
                    .map { File(it) }
                    .firstOrNull { it.exists() }
                    ?.toURI()
                    ?.toString()
                firstLocalUri ?: coverImageUrl.takeIf { it.isNotBlank() }
            }
            else -> null
        }
}

enum class WeatherSeaFilter {
    NONE,
    SUNNY,
    CALM_SEA,
    SUNNY_AND_CALM,
}

fun WeatherInfo.matchesWeatherSeaFilter(filter: WeatherSeaFilter): Boolean =
    when (filter) {
        WeatherSeaFilter.NONE -> true
        WeatherSeaFilter.SUNNY ->
            condition.category == WeatherCategory.CLEAR ||
                condition.category == WeatherCategory.PARTLY_CLOUDY
        WeatherSeaFilter.CALM_SEA ->
            marine?.waveHeightMeters != null && marine.waveHeightMeters <= 0.5
        WeatherSeaFilter.SUNNY_AND_CALM ->
            (
                condition.category == WeatherCategory.CLEAR ||
                    condition.category == WeatherCategory.PARTLY_CLOUDY
                ) &&
                marine?.waveHeightMeters != null &&
                marine.waveHeightMeters <= 0.5
    }

fun WeatherInfo.beachDayScore(distanceKm: Double?): Int {
    var score = 0
    score += when (condition.category) {
        WeatherCategory.CLEAR -> 40
        WeatherCategory.PARTLY_CLOUDY -> 25
        WeatherCategory.CLOUDY -> 10
        else -> 0
    }
    val wave = marine?.waveHeightMeters
    score += when {
        wave == null -> 12
        wave <= 0.3 -> 35
        wave <= 0.6 -> 20
        wave <= 1.0 -> 10
        else -> 0
    }
    val wind = windSpeedKmh
    score += when {
        wind == null -> 5
        wind <= 15 -> 15
        wind <= 25 -> 8
        else -> 0
    }
    if (temperatureCelsius in 22..32) {
        score += 10
    } else if (temperatureCelsius in 18..35) {
        score += 5
    }
    if (distanceKm != null) {
        score += when {
            distanceKm <= 5.0 -> 10
            distanceKm <= 15.0 -> 6
            distanceKm <= 30.0 -> 3
            else -> 0
        }
    }
    return score
}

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
    RATED,
    USER_ADDED,
    VISITED,
}

enum class BeachSortMode {
    DISTANCE,
    RATING,
    NAME,
}

fun Beach.matchesFilter(filter: BeachFilter): Boolean =
    when (filter) {
        BeachFilter.ALL -> true
        BeachFilter.BEACH -> typeRawEn.contains("Beach", ignoreCase = true) ||
            typeRawEn.contains("Seafront", ignoreCase = true)
        BeachFilter.COVE -> typeRawEn.contains("Cove", ignoreCase = true)
        BeachFilter.CLIFF -> typeRawEn.contains("Cliffs", ignoreCase = true)
        BeachFilter.FREE -> managementRawEn.contains("Free", ignoreCase = true)
        BeachFilter.MANAGED -> managementRawEn.contains("Serviced", ignoreCase = true)
        BeachFilter.RATED -> userRating > 0
        BeachFilter.USER_ADDED -> isUserAdded
        BeachFilter.VISITED -> isVisited
    }

fun List<BeachWithDistance>.sortedByMode(mode: BeachSortMode): List<BeachWithDistance> =
    when (mode) {
        BeachSortMode.DISTANCE -> sortedWith(
            compareBy<BeachWithDistance> { it.distanceKm ?: Double.MAX_VALUE }
                .thenBy { it.beach.name },
        )
        BeachSortMode.RATING -> sortedWith(
            compareByDescending<BeachWithDistance> { it.beach.userRating }
                .thenBy { it.distanceKm ?: Double.MAX_VALUE }
                .thenBy { it.beach.name },
        )
        BeachSortMode.NAME -> sortedBy { it.beach.name.lowercase() }
    }

data class MarineInfo(
    val waveHeightMeters: Double?,
    val seaSurfaceTempCelsius: Double?,
    val waveDirection: String?,
    val wavePeriodSeconds: Double?,
)

data class DailyForecast(
    val dateIso: String,
    val condition: WeatherCondition,
    val tempMinCelsius: Int?,
    val tempMaxCelsius: Int,
    val windSpeedMaxKmh: Int?,
    val waveHeightMaxMeters: Double? = null,
    val uvIndexMax: Double? = null,
)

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
    val marine: MarineInfo? = null,
    val dailyForecasts: List<DailyForecast> = emptyList(),
    val uvIndexMax: Double? = null,
)

fun WeatherInfo.forDayOffset(dayOffset: Int): WeatherInfo {
    if (dayOffset <= 0) return this
    val day = dailyForecasts.getOrNull(dayOffset) ?: return this
    val dayMarine = day.waveHeightMaxMeters?.let { maxWave ->
        MarineInfo(
            waveHeightMeters = maxWave,
            seaSurfaceTempCelsius = marine?.seaSurfaceTempCelsius,
            waveDirection = marine?.waveDirection,
            wavePeriodSeconds = marine?.wavePeriodSeconds,
        )
    } ?: marine
    return copy(
        temperatureCelsius = day.tempMaxCelsius,
        tempMinCelsius = day.tempMinCelsius,
        tempMaxCelsius = day.tempMaxCelsius,
        windSpeedKmh = day.windSpeedMaxKmh ?: windSpeedKmh,
        condition = day.condition,
        marine = dayMarine,
        uvIndexMax = day.uvIndexMax ?: uvIndexMax,
    )
}

data class BeachPhoto(
    val thumbnailUrl: String,
    val fullUrl: String,
    val title: String,
    val author: String,
    val license: String,
)

fun RegionEntity.toDomain(beachCount: Int = 0, visitedCount: Int = 0): Region =
    Region(
        id = id,
        name = name,
        slug = slug,
        imageAsset = imageAsset,
        latitude = latitude,
        longitude = longitude,
        zoom = zoom,
        beachCount = beachCount,
        visitedCount = visitedCount,
    )

fun RegionWithCount.toDomain(): Region = region.toDomain(beachCount = beachCount, visitedCount = visitedCount)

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
        surface = if (italian) surfaceIt else surfaceEn,
        wikiSummary = if (italian) wikiSummaryIt else wikiSummaryEn,
        wikiUrl = if (italian) wikiUrlIt else wikiUrlEn,
        coverImageUrl = coverImageUrl,
        userRating = userRating,
        userNotes = userNotes,
        isUserAdded = isUserAdded,
        localPhotoPath = localPhotoPath,
        isVisited = isVisited,
        customCoverUrl = customCoverUrl,
        visitedAtEpochMs = visitedAtEpochMs,
        isUserEdited = isUserEdited,
    )
}

data class BeachVisit(
    val id: Long,
    val beachId: Int,
    val visitedAtEpochMs: Long,
    val note: String,
)

data class Trip(
    val id: Long,
    val title: String,
    val startDateEpochMs: Long = 0L,
    val endDateEpochMs: Long = 0L,
    val notes: String = "",
    val coverPhotoPath: String = "",
    val createdAtEpochMs: Long = 0L,
)

data class TripStop(
    val id: Long,
    val tripId: Long,
    val beachId: Int,
    val stopOrder: Int,
    val visitedAtEpochMs: Long,
    val note: String,
)

data class TripSummary(
    val trip: Trip,
    val stopCount: Int,
    val previewBeach: Beach?,
)

data class TripStopWithBeach(
    val stop: TripStop,
    val beach: Beach,
)

fun BeachVisitEntity.toDomain(): BeachVisit =
    BeachVisit(
        id = id,
        beachId = beachId,
        visitedAtEpochMs = visitedAtEpochMs,
        note = note,
    )

fun TripEntity.toDomain(): Trip =
    Trip(
        id = id,
        title = title,
        startDateEpochMs = startDateEpochMs,
        endDateEpochMs = endDateEpochMs,
        notes = notes,
        coverPhotoPath = coverPhotoPath,
        createdAtEpochMs = createdAtEpochMs,
    )

fun TripStopEntity.toDomain(): TripStop =
    TripStop(
        id = id,
        tripId = tripId,
        beachId = beachId,
        stopOrder = stopOrder,
        visitedAtEpochMs = visitedAtEpochMs,
        note = note,
    )
