package net.robertoaiello.spiagge_italia_v2.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import net.robertoaiello.spiagge_italia_v2.data.local.BeachEntity
import net.robertoaiello.spiagge_italia_v2.data.local.SpiaggeDao
import net.robertoaiello.spiagge_italia_v2.data.location.DistanceCalculator
import net.robertoaiello.spiagge_italia_v2.data.location.LocationProvider
import net.robertoaiello.spiagge_italia_v2.data.location.UserLocation
import net.robertoaiello.spiagge_italia_v2.data.remote.OpenMeteoClient
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.toDomain

class BeachRepository(
    private val dao: SpiaggeDao,
    private val weatherClient: OpenMeteoClient,
    private val locationProvider: LocationProvider,
) {
    fun observeRegions(): Flow<List<Region>> =
        dao.observeRegionsWithCount().map { rows -> rows.map { it.toDomain() } }

    fun observeRegion(regionId: Int): Flow<Region?> =
        dao.observeRegionById(regionId).map { it?.toDomain() }

    fun observeAllBeaches(): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeAllBeaches())

    fun observeBeachesByRegion(regionId: Int): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeBeachesByRegion(regionId))

    fun observeFavorites(): Flow<List<BeachWithDistance>> =
        combineWithLocation(dao.observeFavoriteBeaches())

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

    suspend fun getWeather(
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false,
    ): Result<WeatherInfo> = weatherClient.fetchWeather(latitude, longitude, forceRefresh)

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
