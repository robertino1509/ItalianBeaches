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
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val weather: WeatherInfo) : WeatherUiState
    data object Error : WeatherUiState
}

data class BeachDetailUiState(
    val beachWithDistance: BeachWithDistance? = null,
    val weatherState: WeatherUiState = WeatherUiState.Loading,
    val isLoading: Boolean = true,
)

class BeachDetailViewModel(
    private val beachId: Int,
    private val repository: BeachRepository,
) : ViewModel() {

    private val weatherStateFlow = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)

    val uiState: StateFlow<BeachDetailUiState> = combine(
        repository.observeBeachDetail(beachId),
        weatherStateFlow,
    ) { detail, weather ->
        BeachDetailUiState(
            beachWithDistance = detail,
            weatherState = weather,
            isLoading = detail == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BeachDetailUiState(),
    )

    init {
        loadWeather(forceRefresh = false)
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

    fun toggleFavorite() {
        val current = uiState.value.beachWithDistance?.beach ?: return
        viewModelScope.launch {
            repository.toggleFavorite(current.id, current.isFavorite)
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
