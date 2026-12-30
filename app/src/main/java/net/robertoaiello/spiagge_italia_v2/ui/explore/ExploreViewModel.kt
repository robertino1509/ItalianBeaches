package net.robertoaiello.spiagge_italia_v2.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.location.LocationProvider
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachSortMode
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.beachDayScore
import net.robertoaiello.spiagge_italia_v2.domain.model.forDayOffset
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesWeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.sortedByMode

data class TodayRecommendation(
    val item: BeachWithDistance,
    val weather: WeatherInfo,
    val score: Int,
)

data class ExploreUiState(
    val query: String = "",
    val selectedFilter: BeachFilter = BeachFilter.ALL,
    val sortMode: BeachSortMode = BeachSortMode.DISTANCE,
    val weatherSeaFilter: WeatherSeaFilter = WeatherSeaFilter.NONE,
    val isWeatherFiltering: Boolean = false,
    val weatherSnapshots: Map<Int, WeatherInfo> = emptyMap(),
    val isRecommending: Boolean = false,
    val selectedRecommendDayOffset: Int = 0,
    val recommendations: List<TodayRecommendation> = emptyList(),
    val beaches: List<BeachWithDistance> = emptyList(),
    val hasLocationPermission: Boolean = false,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModel(
    private val repository: BeachRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(BeachFilter.ALL)
    private val sortFlow = MutableStateFlow(BeachSortMode.DISTANCE)
    private val weatherFilterFlow = MutableStateFlow(WeatherSeaFilter.NONE)
    private val isWeatherFilteringFlow = MutableStateFlow(false)
    private val weatherSnapshotsFlow = MutableStateFlow<Map<Int, WeatherInfo>>(emptyMap())
    private val isRecommendingFlow = MutableStateFlow(false)
    private val recommendDayOffsetFlow = MutableStateFlow(0)
    private val recommendationsFlow = MutableStateFlow<List<TodayRecommendation>>(emptyList())

    private var weatherJob: Job? = null

    private val baseBeachesFlow = combine(
        queryFlow.flatMapLatest { repository.searchBeaches(it) },
        filterFlow,
        sortFlow,
    ) { beaches, filter, sortMode ->
        beaches
            .filter { it.beach.matchesFilter(filter) }
            .sortedByMode(sortMode)
    }

    val uiState: StateFlow<ExploreUiState> = combine(
        combine(queryFlow, filterFlow, sortFlow, ::Triple),
        combine(weatherFilterFlow, isWeatherFilteringFlow, weatherSnapshotsFlow, ::Triple),
        combine(isRecommendingFlow, recommendDayOffsetFlow, recommendationsFlow, ::Triple),
        baseBeachesFlow,
        locationProvider.hasPermission,
    ) { (query, filter, sortMode), (weatherFilter, isWeatherFiltering, snapshots), (isRecommending, recommendDayOffset, recommendations), baseBeaches, hasPerm ->
        val finalBeaches = if (weatherFilter == WeatherSeaFilter.NONE) {
            baseBeaches
        } else {
            baseBeaches
                .take(TOP_N_WEATHER_BEACHES)
                .filter { item ->
                    snapshots[item.beach.id]?.matchesWeatherSeaFilter(weatherFilter) == true
                }
        }
        ExploreUiState(
            query = query,
            selectedFilter = filter,
            sortMode = sortMode,
            weatherSeaFilter = weatherFilter,
            isWeatherFiltering = isWeatherFiltering,
            weatherSnapshots = snapshots,
            isRecommending = isRecommending,
            selectedRecommendDayOffset = recommendDayOffset,
            recommendations = recommendations,
            beaches = finalBeaches,
            hasLocationPermission = hasPerm,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExploreUiState(hasLocationPermission = locationProvider.checkPermission()),
    )

    init {
        locationProvider.refreshLocation()
    }

    fun onQueryChange(newQuery: String) {
        queryFlow.value = newQuery
    }

    fun onFilterChange(filter: BeachFilter) {
        filterFlow.value = filter
    }

    fun onSortChange(sortMode: BeachSortMode) {
        sortFlow.value = sortMode
    }

    fun resetFilters() {
        filterFlow.value = BeachFilter.ALL
        weatherFilterFlow.value = WeatherSeaFilter.NONE
        sortFlow.value = BeachSortMode.DISTANCE
        weatherJob?.cancel()
        isWeatherFilteringFlow.value = false
    }

    fun recommendBestBeachToday(
        dayOffset: Int = recommendDayOffsetFlow.value,
        onUnavailable: () -> Unit = {},
    ) {
        if (isRecommendingFlow.value) return
        val clampedDay = dayOffset.coerceIn(0, 4)
        recommendDayOffsetFlow.value = clampedDay
        viewModelScope.launch {
            isRecommendingFlow.value = true
            val candidates = baseBeachesFlow.first().take(20)
            val evaluated = coroutineScope {
                candidates.map { item ->
                    async {
                        val weather = repository.getWeather(
                            latitude = item.beach.latitude,
                            longitude = item.beach.longitude,
                        ).getOrNull() ?: return@async null
                        val dayWeather = weather.forDayOffset(clampedDay)
                        TodayRecommendation(
                            item = item,
                            weather = dayWeather,
                            score = dayWeather.beachDayScore(item.distanceKm),
                        )
                    }
                }.awaitAll().filterNotNull()
            }
            val top5 = evaluated
                .sortedByDescending { it.score }
                .take(5)
            isRecommendingFlow.value = false
            if (top5.isNotEmpty()) {
                recommendationsFlow.value = top5
            } else {
                onUnavailable()
            }
        }
    }

    fun dismissRecommendation() {
        recommendationsFlow.value = emptyList()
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

    fun onLocationPermissionResult() {
        locationProvider.refreshLocation()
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
            ExploreViewModel(repository, locationProvider) as T
    }

    private companion object {
        const val TOP_N_WEATHER_BEACHES = 20
    }
}
