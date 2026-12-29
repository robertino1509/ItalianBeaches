package net.robertoaiello.spiagge_italia_v2.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachPhoto
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachVisit
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.TripSummary
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val weather: WeatherInfo) : WeatherUiState
    data object Error : WeatherUiState
}

sealed interface PhotosUiState {
    data object Loading : PhotosUiState
    data class Success(val photos: List<BeachPhoto>) : PhotosUiState
    data object Error : PhotosUiState
}

data class BeachDetailUiState(
    val beachWithDistance: BeachWithDistance? = null,
    val visits: List<BeachVisit> = emptyList(),
    val trips: List<TripSummary> = emptyList(),
    val weatherState: WeatherUiState = WeatherUiState.Loading,
    val photosState: PhotosUiState = PhotosUiState.Loading,
    val isLoading: Boolean = true,
)

class BeachDetailViewModel(
    private val beachId: Int,
    private val repository: BeachRepository,
) : ViewModel() {

    private val weatherStateFlow = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    private val photosStateFlow = MutableStateFlow<PhotosUiState>(PhotosUiState.Loading)

    val uiState: StateFlow<BeachDetailUiState> = combine(
        repository.observeBeachDetail(beachId),
        repository.observeBeachVisits(beachId),
        repository.observeTripSummaries(),
        weatherStateFlow,
        photosStateFlow,
    ) { detail, visits, trips, weather, photos ->
        BeachDetailUiState(
            beachWithDistance = detail,
            visits = visits,
            trips = trips,
            weatherState = weather,
            photosState = photos,
            isLoading = detail == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BeachDetailUiState(),
    )

    init {
        loadWeather(forceRefresh = false)
        loadPhotos(forceRefresh = false)
    }

    fun loadWeather(forceRefresh: Boolean) {
        viewModelScope.launch {
            weatherStateFlow.value = WeatherUiState.Loading
            val detail = repository.observeBeachDetail(beachId).filterNotNull().first()
            val result = repository.getWeather(
                latitude = detail.beach.latitude,
                longitude = detail.beach.longitude,
                forceRefresh = forceRefresh,
            )
            weatherStateFlow.value = result.fold(
                onSuccess = { WeatherUiState.Success(it) },
                onFailure = { WeatherUiState.Error },
            )
        }
    }

    fun loadPhotos(forceRefresh: Boolean) {
        viewModelScope.launch {
            photosStateFlow.value = PhotosUiState.Loading
            val detail = repository.observeBeachDetail(beachId).filterNotNull().first()
            val result = repository.getBeachPhotos(detail.beach, forceRefresh)
            photosStateFlow.value = result.fold(
                onSuccess = { PhotosUiState.Success(it) },
                onFailure = { PhotosUiState.Error },
            )
        }
    }

    fun toggleFavorite() {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.toggleFavorite(current.id, current.isFavorite)
        }
    }

    fun toggleVisited() {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.toggleVisited(current.id, current.isVisited)
        }
    }

    fun setVisitedDate(epochMs: Long) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.updateVisitedDate(current.id, epochMs)
        }
    }

    fun addVisit(visitedAtEpochMs: Long, note: String) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.addBeachVisit(current.id, visitedAtEpochMs, note)
        }
    }

    fun deleteVisit(visitId: Long) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.deleteBeachVisit(current.id, visitId)
        }
    }

    fun addToTrip(tripId: Long, note: String = "") {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.addBeachToTrip(
                tripId = tripId,
                beachId = current.id,
                visitedAtEpochMs = current.visitedAtEpochMs,
                note = note,
            )
        }
    }

    fun createTripAndAddBeach(title: String) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val newTripId = repository.saveTrip(
                id = null,
                title = clean,
                startDateEpochMs = 0L,
                endDateEpochMs = 0L,
                notes = "",
                coverPhotoPath = "",
            )
            repository.addBeachToTrip(
                tripId = newTripId,
                beachId = current.id,
                visitedAtEpochMs = current.visitedAtEpochMs,
                note = "",
            )
        }
    }

    fun setRating(rating: Int) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        val next = if (current.userRating == rating) 0 else rating
        viewModelScope.launch {
            repository.updateUserRating(current.id, next)
        }
    }

    fun saveNotes(notes: String) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.updateUserNotes(current.id, notes)
        }
    }

    fun deleteUserBeach(onDeleted: () -> Unit) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        if (!current.isUserAdded) return
        viewModelScope.launch {
            repository.deleteUserBeach(current.id)
            onDeleted()
        }
    }

    fun addLocalPhoto(path: String) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.addLocalPhoto(
                beachId = current.id,
                currentPaths = current.localPhotoPaths,
                newPath = path,
            )
        }
    }

    fun removeLocalPhoto(path: String) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.removeLocalPhoto(
                beachId = current.id,
                currentPaths = current.localPhotoPaths,
                pathToRemove = path,
                currentCustomCoverUrl = current.customCoverUrl,
            )
        }
    }

    fun setCustomCover(url: String) {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.updateCustomCoverUrl(current.id, url)
        }
    }

    fun restoreDefaultCover() {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.updateCustomCoverUrl(current.id, "")
        }
    }

    class Factory(
        private val beachId: Int,
        private val repository: BeachRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BeachDetailViewModel(beachId, repository) as T
    }
}
