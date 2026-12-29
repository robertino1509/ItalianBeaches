package net.robertoaiello.spiagge_italia_v2.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.TripSummary

data class TripsUiState(
    val trips: List<TripSummary> = emptyList(),
    val isLoading: Boolean = true,
)

class TripsViewModel(
    private val repository: BeachRepository,
) : ViewModel() {

    val uiState: StateFlow<TripsUiState> = repository.observeTripSummaries()
        .map { TripsUiState(trips = it, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TripsUiState(),
        )

    fun saveTrip(
        id: Long?,
        title: String,
        startDateEpochMs: Long,
        endDateEpochMs: Long,
        notes: String,
        coverPhotoPath: String,
        onSaved: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val savedId = repository.saveTrip(
                id = id,
                title = title,
                startDateEpochMs = startDateEpochMs,
                endDateEpochMs = endDateEpochMs,
                notes = notes,
                coverPhotoPath = coverPhotoPath,
            )
            onSaved(savedId)
        }
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
        }
    }

    class Factory(
        private val repository: BeachRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TripsViewModel(repository) as T
    }
}
