package net.robertoaiello.spiagge_italia_v2.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import net.robertoaiello.spiagge_italia_v2.data.local.BackupStats
import net.robertoaiello.spiagge_italia_v2.data.local.BeachEntity
import net.robertoaiello.spiagge_italia_v2.data.local.BeachVisitEntity
import net.robertoaiello.spiagge_italia_v2.data.local.CustomBeachesBackupManager
import net.robertoaiello.spiagge_italia_v2.data.local.SpiaggeDao
import net.robertoaiello.spiagge_italia_v2.data.local.TripEntity
import net.robertoaiello.spiagge_italia_v2.data.local.TripStopEntity
import net.robertoaiello.spiagge_italia_v2.data.local.UserBackupManager
import net.robertoaiello.spiagge_italia_v2.data.location.DistanceCalculator
import net.robertoaiello.spiagge_italia_v2.data.location.LocationProvider
import net.robertoaiello.spiagge_italia_v2.data.location.UserLocation
import net.robertoaiello.spiagge_italia_v2.data.remote.OpenMeteoClient
import net.robertoaiello.spiagge_italia_v2.data.remote.PlaceLookupClient
import net.robertoaiello.spiagge_italia_v2.data.remote.PlaceSuggestion
import net.robertoaiello.spiagge_italia_v2.data.remote.WikimediaPhotosClient
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachPhoto
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachVisit
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.Trip
import net.robertoaiello.spiagge_italia_v2.domain.model.TripStopWithBeach
import net.robertoaiello.spiagge_italia_v2.domain.model.TripSummary
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.toDomain
import java.io.File
import java.io.InputStream
import java.io.OutputStream

class BeachRepository(
    private val dao: SpiaggeDao,
    private val weatherClient: OpenMeteoClient,
    private val photosClient: WikimediaPhotosClient,
    private val locationProvider: LocationProvider,
    private val placeLookupClient: PlaceLookupClient = PlaceLookupClient(),
) {
    fun observeRegions(): Flow<List<Region>> =
        dao.observeRegionsWithCount().map { rows -> rows.map { it.toDomain() } }

    fun observeAllRegions(): Flow<List<Region>> =
        dao.observeAllRegions().map { rows -> rows.map { it.toDomain() } }

    fun observeRegion(regionId: Int): Flow<Region?> =
        dao.observeRegionById(regionId).map { it?.toDomain() }

    fun observeAllBeaches(): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeAllBeaches())

    fun observeBeachesByRegion(regionId: Int): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeBeachesByRegion(regionId))

    fun observeFavorites(): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeFavoriteBeaches())

    fun observeUserAddedBeaches(): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeUserAddedBeaches())

    fun observePersonalBeaches(): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observePersonalBeaches())

    suspend fun updateBeachCoordinates(beachId: Int, latitude: Double, longitude: Double) {
        dao.updateCoordinates(beachId, latitude, longitude)
    }

    fun observeVisitedBeaches(): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeVisitedBeaches())

    fun observeVisitedCount(): Flow<Int> = dao.observeVisitedCount()

    fun observeTotalBeachCount(): Flow<Int> = dao.observeTotalBeachCount()

    fun searchBeaches(query: String): Flow<List<BeachWithDistance>> {
        val trimmed = query.trim()
        val source = if (trimmed.isEmpty()) {
            dao.observeAllBeaches()
        } else {
            dao.searchBeaches("%$trimmed%")
        }
        return combineWithLocation(source)
    }

    fun observeBeachDetail(beachId: Int): Flow<BeachWithDistance?> =
        combine(
            dao.observeBeachById(beachId),
            locationProvider.location,
        ) { entity, userLoc ->
            entity?.let { toBeachWithDistance(it, userLoc) }
        }

    suspend fun toggleFavorite(beachId: Int, currentFavorite: Boolean) {
        dao.setFavorite(beachId, !currentFavorite)
    }

    suspend fun toggleVisited(
        beachId: Int,
        currentVisited: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val nextVisited = !currentVisited
        if (nextVisited) {
            dao.setVisited(beachId, true, nowMs)
            val existingVisits = dao.getVisitsForBeach(beachId)
            if (existingVisits.isEmpty()) {
                dao.insertVisit(
                    BeachVisitEntity(
                        beachId = beachId,
                        visitedAtEpochMs = nowMs,
                        note = "",
                    ),
                )
            }
        } else {
            dao.setVisited(beachId, false, 0L)
            dao.deleteVisitsForBeach(beachId)
        }
    }

    suspend fun updateVisitedDate(beachId: Int, visitedAtEpochMs: Long) {
        val clean = visitedAtEpochMs.coerceAtLeast(0L)
        dao.updateVisitedAt(beachId, clean)
        val visits = dao.getVisitsForBeach(beachId)
        if (visits.isEmpty()) {
            dao.insertVisit(BeachVisitEntity(beachId = beachId, visitedAtEpochMs = clean, note = ""))
        } else {
            val latest = visits.first()
            dao.insertVisit(latest.copy(visitedAtEpochMs = clean))
        }
    }

    fun observeBeachVisits(beachId: Int): Flow<List<BeachVisit>> =
        dao.observeVisitsForBeach(beachId).map { list -> list.map { it.toDomain() } }

    suspend fun addBeachVisit(beachId: Int, visitedAtEpochMs: Long, note: String = "") {
        val cleanDate = visitedAtEpochMs.coerceAtLeast(0L)
        dao.insertVisit(
            BeachVisitEntity(
                beachId = beachId,
                visitedAtEpochMs = cleanDate,
                note = note.trim(),
            ),
        )
        val maxDate = dao.getVisitsForBeach(beachId).maxOfOrNull { it.visitedAtEpochMs } ?: cleanDate
        dao.setVisited(beachId, true, maxDate)
    }

    suspend fun deleteBeachVisit(beachId: Int, visitId: Long) {
        dao.deleteVisit(visitId)
        val remaining = dao.getVisitsForBeach(beachId)
        if (remaining.isEmpty()) {
            dao.setVisited(beachId, false, 0L)
        } else {
            val maxDate = remaining.maxOfOrNull { it.visitedAtEpochMs } ?: 0L
            dao.setVisited(beachId, true, maxDate)
        }
    }

    // Trips & Trip stops
    fun observeTripSummaries(): Flow<List<TripSummary>> =
        combine(
            dao.observeAllTrips(),
            dao.observeAllTripStops(),
            dao.observeAllBeaches(),
        ) { trips, stops, beaches ->
            val beachById = beaches.associateBy { it.id }
            val stopsByTrip = stops.groupBy { it.tripId }
            trips.map { tripEntity ->
                val tripStops = stopsByTrip[tripEntity.id].orEmpty()
                val preview = tripStops.firstNotNullOfOrNull { beachById[it.beachId]?.toDomain() }
                TripSummary(
                    trip = tripEntity.toDomain(),
                    stopCount = tripStops.size,
                    previewBeach = preview,
                )
            }
        }

    fun observeTripDetail(tripId: Long): Flow<Pair<Trip, List<TripStopWithBeach>>?> =
        combine(
            dao.observeTripById(tripId),
            dao.observeStopsForTrip(tripId),
            dao.observeAllBeaches(),
        ) { tripEntity, stopEntities, beaches ->
            val trip = tripEntity?.toDomain() ?: return@combine null
            val beachById = beaches.associateBy { it.id }
            val stops = stopEntities.mapNotNull { stop ->
                val beach = beachById[stop.beachId]?.toDomain() ?: return@mapNotNull null
                TripStopWithBeach(stop = stop.toDomain(), beach = beach)
            }
            trip to stops
        }

    suspend fun saveTrip(
        id: Long?,
        title: String,
        startDateEpochMs: Long,
        endDateEpochMs: Long,
        notes: String,
        coverPhotoPath: String,
        createdAtEpochMs: Long = System.currentTimeMillis(),
    ): Long {
        val cleanTitle = title.trim()
        val entity = TripEntity(
            id = id ?: 0L,
            title = cleanTitle,
            startDateEpochMs = startDateEpochMs,
            endDateEpochMs = endDateEpochMs,
            notes = notes.trim(),
            coverPhotoPath = coverPhotoPath.trim(),
            createdAtEpochMs = createdAtEpochMs,
        )
        return dao.upsertTrip(entity)
    }

    suspend fun deleteTrip(tripId: Long) {
        dao.deleteStopsForTrip(tripId)
        dao.deleteTrip(tripId)
    }

    suspend fun addBeachToTrip(
        tripId: Long,
        beachId: Int,
        visitedAtEpochMs: Long = 0L,
        note: String = "",
    ) {
        val nextOrder = dao.getMaxStopOrder(tripId) + 1
        dao.insertTripStop(
            TripStopEntity(
                tripId = tripId,
                beachId = beachId,
                stopOrder = nextOrder,
                visitedAtEpochMs = visitedAtEpochMs,
                note = note.trim(),
            ),
        )
    }

    suspend fun updateTripStopNote(stopId: Long, note: String) {
        dao.updateTripStopNote(stopId, note.trim())
    }

    suspend fun removeTripStop(stopId: Long) {
        dao.deleteTripStop(stopId)
    }

    suspend fun updateUserRating(beachId: Int, rating: Int) {
        dao.updateUserRating(beachId, rating.coerceIn(0, 5))
    }

    suspend fun updateUserNotes(beachId: Int, notes: String) {
        dao.updateUserNotes(beachId, notes.trim())
    }

    suspend fun updateCustomCoverUrl(beachId: Int, customCoverUrl: String) {
        dao.updateCustomCoverUrl(beachId, customCoverUrl.trim())
    }

    suspend fun exportBackupJson(): Pair<String, Int> =
        UserBackupManager.exportToJson(dao)

    suspend fun importBackupJson(rawJson: String): Int =
        UserBackupManager.importFromJson(rawJson, dao)

    suspend fun exportFullBackupZip(outputStream: OutputStream): BackupStats =
        UserBackupManager.exportFullZip(dao, outputStream)

    suspend fun importAutoBackup(inputStream: InputStream, photosDir: File): BackupStats =
        UserBackupManager.importAutoDetect(inputStream, photosDir, dao)

    suspend fun saveUserBeach(
        id: Int?,
        regionId: Int,
        regionName: String,
        name: String,
        province: String,
        description: String,
        latitude: Double,
        longitude: Double,
        typeIt: String,
        typeEn: String,
        managementIt: String,
        managementEn: String,
        services: String,
        localPhotoPath: String,
        isFavorite: Boolean = false,
        userRating: Int = 0,
        userNotes: String = "",
        isVisited: Boolean = false,
        customCoverUrl: String = "",
        visitedAtEpochMs: Long = 0L,
        servicesEn: String? = null,
    ): Int {
        val existing = if (id != null && id > 0) dao.getBeachById(id) else null
        val targetId = if (id != null && id > 0) {
            id
        } else {
            maxOf(dao.getMaxBeachId(), 100_000) + 1
        }
        val cleanName = name.trim()
        val cleanDesc = description.trim()
        val cleanServices = services.trim()
        val cleanServicesEn = servicesEn?.trim()?.takeIf { it.isNotEmpty() } ?: cleanServices
        val updatedEntity = if (existing != null && !existing.isUserAdded) {
            existing.copy(
                regionId = regionId,
                regionName = regionName,
                nameIt = cleanName,
                nameEn = cleanName,
                descriptionIt = cleanDesc,
                descriptionEn = cleanDesc,
                province = province.trim(),
                latitude = latitude,
                longitude = longitude,
                typeIt = typeIt,
                typeEn = typeEn,
                managementIt = managementIt,
                managementEn = managementEn,
                servicesIt = cleanServices,
                servicesEn = cleanServicesEn,
                localPhotoPath = localPhotoPath,
                customCoverUrl = customCoverUrl,
                isUserEdited = true,
            )
        } else {
            BeachEntity(
                id = targetId,
                regionId = regionId,
                nameIt = cleanName,
                nameEn = cleanName,
                descriptionIt = cleanDesc,
                descriptionEn = cleanDesc,
                latitude = latitude,
                longitude = longitude,
                regionName = regionName,
                province = province.trim(),
                typeIt = typeIt,
                typeEn = typeEn,
                crowding = existing?.crowding ?: "Media",
                managementIt = managementIt,
                managementEn = managementEn,
                servicesIt = cleanServices,
                servicesEn = cleanServicesEn,
                thumbnailAsset = existing?.thumbnailAsset ?: "",
                isFavorite = isFavorite,
                userRating = userRating,
                userNotes = userNotes,
                isUserAdded = true,
                localPhotoPath = localPhotoPath,
                isVisited = isVisited,
                customCoverUrl = customCoverUrl,
                visitedAtEpochMs = visitedAtEpochMs,
            )
        }
        dao.upsertBeach(updatedEntity)
        return targetId
    }

    suspend fun deleteUserBeach(beachId: Int) {
        dao.deleteUserBeach(beachId)
    }

    suspend fun addLocalPhoto(
        beachId: Int,
        currentPaths: List<String>,
        newPath: String,
    ) {
        val cleanNew = newPath.trim()
        if (cleanNew.isEmpty()) return
        val updated = (currentPaths + cleanNew).distinct().joinToString("\n")
        dao.updateLocalPhotoPath(beachId, updated)
    }

    suspend fun removeLocalPhoto(
        beachId: Int,
        currentPaths: List<String>,
        pathToRemove: String,
        currentCustomCoverUrl: String = "",
    ) {
        val updated = currentPaths
            .filterNot { it == pathToRemove }
            .joinToString("\n")
        dao.updateLocalPhotoPath(beachId, updated)
        if (currentCustomCoverUrl.isNotBlank()) {
            val removedFileUri = File(pathToRemove).toURI().toString()
            if (currentCustomCoverUrl == pathToRemove || currentCustomCoverUrl == removedFileUri) {
                dao.updateCustomCoverUrl(beachId, "")
            }
        }
        runCatching { File(pathToRemove).delete() }
    }

    suspend fun exportCustomBeachesJson(): Pair<String, Int> =
        CustomBeachesBackupManager.exportToJson(dao)

    suspend fun importCustomBeachesJson(rawJson: String): Int =
        CustomBeachesBackupManager.importFromJson(rawJson, dao)

    suspend fun getWeather(
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false,
    ): Result<WeatherInfo> = weatherClient.fetchWeather(latitude, longitude, forceRefresh)

    suspend fun getBeachPhotos(
        beach: Beach,
        forceRefresh: Boolean = false,
    ): Result<List<BeachPhoto>> = photosClient.fetchBeachPhotos(beach, forceRefresh)

    suspend fun lookupPlace(
        latitude: Double,
        longitude: Double,
    ): Result<PlaceSuggestion> = placeLookupClient.lookupPlace(latitude, longitude)

    private fun combineWithLocation(
        beachesFlow: Flow<List<BeachEntity>>,
    ): Flow<List<BeachWithDistance>> =
        combine(beachesFlow, locationProvider.location) { entities, userLoc ->
            val mapped = entities.map { toBeachWithDistance(it, userLoc) }
            if (userLoc != null) {
                mapped.sortedWith(
                    compareBy<BeachWithDistance> { it.distanceKm ?: Double.MAX_VALUE }
                        .thenBy { it.beach.name },
                )
            } else {
                mapped.sortedBy { it.beach.name }
            }
        }

    private fun toBeachWithDistance(
        entity: BeachEntity,
        userLoc: UserLocation?,
    ): BeachWithDistance {
        val domain = entity.toDomain()
        val dist = userLoc?.let {
            DistanceCalculator.distanceKm(it.latitude, it.longitude, domain.latitude, domain.longitude)
        }
        return BeachWithDistance(beach = domain, distanceKm = dist)
    }
}
