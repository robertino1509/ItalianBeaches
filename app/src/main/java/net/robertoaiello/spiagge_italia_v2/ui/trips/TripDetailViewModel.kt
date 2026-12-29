package net.robertoaiello.spiagge_italia_v2.ui.trips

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
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.Trip
import net.robertoaiello.spiagge_italia_v2.domain.model.TripStopWithBeach

data class TripDetailUiState(
    val trip: Trip? = null,
    val stops: List<TripStopWithBeach> = emptyList(),
    val searchableBeaches: List<BeachWithDistance> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
)

class TripDetailViewModel(
    private val tripId: Long,
    private val repository: BeachRepository,
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")

    val uiState: StateFlow<TripDetailUiState> = combine(
        repository.observeTripDetail(tripId),
        repository.observeAllBeaches(),
        searchQueryFlow,
    ) { detail, allBeaches, query ->
        val q = query.trim()
        val filtered = if (q.isEmpty()) {
            allBeaches.take(30)
        } else {
            allBeaches.filter {
                it.beach.name.contains(q, ignoreCase = true) ||
                    it.beach.province.contains(q, ignoreCase = true) ||
                    it.beach.regionName.contains(q, ignoreCase = true)
            }.take(40)
        }
        TripDetailUiState(
            trip = detail?.first,
            stops = detail?.second.orEmpty(),
            searchableBeaches = filtered,
            searchQuery = query,
            isLoading = detail == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TripDetailUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun updateTrip(
        title: String,
        startDateEpochMs: Long,
        endDateEpochMs: Long,
        notes: String,
        coverPhotoPath: String,
    ) {
        val current = uiState.value.trip ?: return
        viewModelScope.launch {
            repository.saveTrip(
                id = current.id,
                title = title,
                startDateEpochMs = startDateEpochMs,
                endDateEpochMs = endDateEpochMs,
                notes = notes,
                coverPhotoPath = coverPhotoPath,
                createdAtEpochMs = current.createdAtEpochMs,
            )
        }
    }

    fun deleteTrip(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            onDeleted()
        }
    }

    fun addStop(beachId: Int, note: String = "") {
        viewModelScope.launch {
            repository.addBeachToTrip(tripId = tripId, beachId = beachId, note = note)
        }
    }

    fun updateStopNote(stopId: Long, note: String) {
        viewModelScope.launch {
            repository.updateTripStopNote(stopId, note)
        }
    }

    fun removeStop(stopId: Long) {
        viewModelScope.launch {
            repository.removeTripStop(stopId)
        }
    }

    class Factory(
        private val tripId: Long,
        private val repository: BeachRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TripDetailViewModel(tripId, repository) as T
    }
}
