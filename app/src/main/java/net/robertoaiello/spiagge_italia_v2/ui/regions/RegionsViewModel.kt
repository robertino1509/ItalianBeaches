package net.robertoaiello.spiagge_italia_v2.ui.regions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.Region

data class RegionsUiState(
    val regions: List<Region> = emptyList(),
    val isLoading: Boolean = true,
)

class RegionsViewModel(
    repository: BeachRepository,
) : ViewModel() {

    val uiState: StateFlow<RegionsUiState> = repository.observeRegions()
        .map { RegionsUiState(regions = it, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RegionsUiState(),
        )

    class Factory(
        private val repository: BeachRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RegionsViewModel(repository) as T
    }
}
