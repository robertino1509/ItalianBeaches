package net.robertoaiello.spiagge_italia_v2.ui.regions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesFilter

data class RegionBeachesUiState(
    val region: Region? = null,
    val query: String = "",
    val selectedFilter: BeachFilter = BeachFilter.ALL,
    val beaches: List<BeachWithDistance> = emptyList(),
    val isLoading: Boolean = true,
)

class RegionBeachesViewModel(
    regionId: Int,
    private val repository: BeachRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(BeachFilter.ALL)

    val uiState: StateFlow<RegionBeachesUiState> = combine(
        repository.observeRegion(regionId),
        repository.observeBeachesByRegion(regionId),
        queryFlow,
        filterFlow,
    ) { region, beaches, query, filter ->
        val q = query.trim()
        val filtered = beaches.filter { item ->
            item.beach.matchesFilter(filter) &&
                (q.isEmpty() || item.beach.name.contains(q, ignoreCase = true) || item.beach.province.contains(q, ignoreCase = true))
        }
        RegionBeachesUiState(
            region = region,
            query = query,
            selectedFilter = filter,
            beaches = filtered,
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

    fun toggleFavorite(beachId: Int, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(beachId, currentFavorite)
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
}
