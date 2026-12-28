package net.robertoaiello.spiagge_italia_v2.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.location.LocationProvider
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.ui.components.MapCameraTarget

data class AllBeachesMapUiState(
    val regions: List<Region> = emptyList(),
    val visibleBeaches: List<BeachWithDistance> = emptyList(),
    val selectedRegionId: Int? = null,
    val favoritesOnly: Boolean = false,
    val visitedOnly: Boolean = false,
    val selectedBeach: BeachWithDistance? = null,
    val cameraTarget: MapCameraTarget? = null,
)

class AllBeachesMapViewModel(
    private val repository: BeachRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val selectedRegionIdFlow = MutableStateFlow<Int?>(null)
    private val favoritesOnlyFlow = MutableStateFlow(false)
    private val visitedOnlyFlow = MutableStateFlow(false)
    private val selectedBeachIdFlow = MutableStateFlow<Int?>(null)
    private val cameraTargetFlow = MutableStateFlow<MapCameraTarget?>(null)
    private var cameraRequestCounter = 0

    val uiState: StateFlow<AllBeachesMapUiState> = combine(
        repository.observeRegions(),
        repository.observeAllBeaches(),
        combine(selectedRegionIdFlow, favoritesOnlyFlow, visitedOnlyFlow, ::Triple),
        selectedBeachIdFlow,
    ) { regions, allBeaches, (regionId, favOnly, visitedOnly), selectedId ->
        val filtered = allBeaches.filter { item ->
            val matchesRegion = regionId == null || item.beach.regionId == regionId
            val matchesFav = !favOnly || item.beach.isFavorite
            val matchesVisited = !visitedOnly || item.beach.isVisited
            matchesRegion && matchesFav && matchesVisited
        }
        val selected = selectedId?.let { id -> allBeaches.find { it.beach.id == id } }
        AllBeachesMapUiState(
            regions = regions,
            visibleBeaches = filtered,
            selectedRegionId = regionId,
            favoritesOnly = favOnly,
            visitedOnly = visitedOnly,
            selectedBeach = selected,
            cameraTarget = cameraTargetFlow.value,
        )
    }.combine(cameraTargetFlow) { state, target ->
        state.copy(cameraTarget = target)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AllBeachesMapUiState(),
    )

    fun selectRegion(region: Region?) {
        selectedRegionIdFlow.value = region?.id
        if (region != null) {
            cameraRequestCounter++
            cameraTargetFlow.value = MapCameraTarget(
                latitude = region.latitude,
                longitude = region.longitude,
                zoom = region.zoom.toDouble().coerceIn(6.5, 10.0),
                requestKey = cameraRequestCounter,
            )
        } else {
            cameraRequestCounter++
            cameraTargetFlow.value = MapCameraTarget(
                latitude = 41.9,
                longitude = 12.5,
                zoom = 5.3,
                requestKey = cameraRequestCounter,
            )
        }
    }

    fun toggleFavoritesOnly() {
        favoritesOnlyFlow.value = !favoritesOnlyFlow.value
    }

    fun toggleVisitedOnly() {
        visitedOnlyFlow.value = !visitedOnlyFlow.value
    }

    fun selectBeach(beachId: Int?) {
        selectedBeachIdFlow.value = beachId
    }

    fun centerOnUserLocation() {
        locationProvider.refreshLocation()
        val loc = locationProvider.location.value ?: return
        cameraRequestCounter++
        cameraTargetFlow.value = MapCameraTarget(
            latitude = loc.latitude,
            longitude = loc.longitude,
            zoom = 10.5,
            requestKey = cameraRequestCounter,
        )
    }

    fun toggleFavorite(beachId: Int, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(beachId, currentFavorite)
        }
    }

    fun toggleVisited(beachId: Int, currentVisited: Boolean) {
        viewModelScope.launch {
            repository.toggleVisited(beachId, currentVisited)
        }
    }

    class Factory(
        private val repository: BeachRepository,
        private val locationProvider: LocationProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AllBeachesMapViewModel(repository, locationProvider) as T
    }
}
