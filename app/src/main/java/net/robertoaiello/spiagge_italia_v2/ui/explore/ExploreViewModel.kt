package net.robertoaiello.spiagge_italia_v2.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.location.LocationProvider
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesFilter

data class ExploreUiState(
    val query: String = "",
    val selectedFilter: BeachFilter = BeachFilter.ALL,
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

    val uiState: StateFlow<ExploreUiState> = combine(
        queryFlow,
        filterFlow,
        queryFlow.flatMapLatest { repository.searchBeaches(it) },
        locationProvider.hasPermission,
    ) { query, filter, beaches, hasPerm ->
        val filtered = beaches.filter { it.beach.matchesFilter(filter) }
        ExploreUiState(
            query = query,
            selectedFilter = filter,
            beaches = filtered,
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

    fun onLocationPermissionResult() {
        locationProvider.refreshLocation()
    }

    fun toggleFavorite(beachId: Int, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(beachId, currentFavorite)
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
}
