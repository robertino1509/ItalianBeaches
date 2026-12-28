package net.robertoaiello.spiagge_italia_v2.ui.regions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachSortMode
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesWeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.sortedByMode

data class RegionBeachesUiState(
    val region: Region? = null,
    val query: String = "",
    val selectedFilter: BeachFilter = BeachFilter.ALL,
    val sortMode: BeachSortMode = BeachSortMode.DISTANCE,
    val weatherSeaFilter: WeatherSeaFilter = WeatherSeaFilter.NONE,
    val isWeatherFiltering: Boolean = false,
    val weatherSnapshots: Map<Int, WeatherInfo> = emptyMap(),
    val beaches: List<BeachWithDistance> = emptyList(),
    val regionVisitedCount: Int = 0,
    val regionTotalCount: Int = 0,
    val isLoading: Boolean = true,
)

class RegionBeachesViewModel(
    regionId: Int,
    private val repository: BeachRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(BeachFilter.ALL)
    private val sortFlow = MutableStateFlow(BeachSortMode.DISTANCE)
    private val weatherFilterFlow = MutableStateFlow(WeatherSeaFilter.NONE)
    private val isWeatherFilteringFlow = MutableStateFlow(false)
    private val weatherSnapshotsFlow = MutableStateFlow<Map<Int, WeatherInfo>>(emptyMap())

    private var weatherJob: Job? = null

    private val regionBeachesFlow = repository.observeBeachesByRegion(regionId)

    private val baseBeachesFlow = combine(
        regionBeachesFlow,
        queryFlow,
        filterFlow,
        sortFlow,
    ) { beaches, query, filter, sortMode ->
        val q = query.trim()
        beaches.filter { item ->
            item.beach.matchesFilter(filter) &&
                (q.isEmpty() || item.beach.name.contains(q, ignoreCase = true) || item.beach.province.contains(q, ignoreCase = true))
        }.sortedByMode(sortMode)
    }

    val uiState: StateFlow<RegionBeachesUiState> = combine(
        repository.observeRegion(regionId),
        combine(queryFlow, filterFlow, sortFlow, ::Triple),
        combine(weatherFilterFlow, isWeatherFilteringFlow, weatherSnapshotsFlow, ::Triple),
        regionBeachesFlow,
        baseBeachesFlow,
    ) { region, (query, filter, sortMode), (weatherFilter, isWeatherFiltering, snapshots), allRegionBeaches, baseBeaches ->
        val finalBeaches = if (weatherFilter == WeatherSeaFilter.NONE) {
            baseBeaches
        } else {
            baseBeaches
                .take(TOP_N_WEATHER_BEACHES)
                .filter { item ->
                    snapshots[item.beach.id]?.matchesWeatherSeaFilter(weatherFilter) == true
                }
        }
        RegionBeachesUiState(
            region = region,
            query = query,
            selectedFilter = filter,
            sortMode = sortMode,
            weatherSeaFilter = weatherFilter,
            isWeatherFiltering = isWeatherFiltering,
            weatherSnapshots = snapshots,
            beaches = finalBeaches,
            regionVisitedCount = allRegionBeaches.count { it.beach.isVisited },
            regionTotalCount = allRegionBeaches.size,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RegionBeachesUiState(),
    )

    fun onQueryChange(newQuery: String) {
        queryFlow.value = newQuery
    }

    fun onFilterChange(filter: BeachFilter) {
        filterFlow.value = filter
    }

    fun onSortChange(sortMode: BeachSortMode) {
        sortFlow.value = sortMode
    }

    fun onWeatherSeaFilterChange(filter: WeatherSeaFilter) {
        val next = if (weatherFilterFlow.value == filter) WeatherSeaFilter.NONE else filter
        weatherFilterFlow.value = next
        weatherJob?.cancel()
        if (next == WeatherSeaFilter.NONE) {
            isWeatherFilteringFlow.value = false
            return
        }
        weatherJob = viewModelScope.launch {
            isWeatherFilteringFlow.value = true
            val top20 = baseBeachesFlow.first().take(TOP_N_WEATHER_BEACHES)
            val fetched = coroutineScope {
                top20.map { item ->
                    async {
                        val result = repository.getWeather(
                            latitude = item.beach.latitude,
                            longitude = item.beach.longitude,
                        )
                        result.getOrNull()?.let { item.beach.id to it }
                    }
                }.awaitAll().filterNotNull().toMap()
            }
            weatherSnapshotsFlow.value = weatherSnapshotsFlow.value + fetched
            isWeatherFilteringFlow.value = false
        }
    }

    fun resetFilters() {
        filterFlow.value = BeachFilter.ALL
        weatherFilterFlow.value = WeatherSeaFilter.NONE
        sortFlow.value = BeachSortMode.DISTANCE
        weatherJob?.cancel()
        isWeatherFilteringFlow.value = false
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
        private val regionId: Int,
        private val repository: BeachRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RegionBeachesViewModel(regionId, repository) as T
    }

    private companion object {
        const val TOP_N_WEATHER_BEACHES = 20
    }
}
