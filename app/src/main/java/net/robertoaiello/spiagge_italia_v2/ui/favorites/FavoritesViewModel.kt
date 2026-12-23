package net.robertoaiello.spiagge_italia_v2.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.local.BackupStats
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachSortMode
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.sortedByMode
import java.io.File
import java.io.InputStream
import java.io.OutputStream

data class FavoritesUiState(
    val beaches: List<BeachWithDistance> = emptyList(),
    val favoritesCount: Int = 0,
    val userAddedCount: Int = 0,
    val visitedCount: Int = 0,
    val totalBeachCount: Int = 0,
    val showUserAddedTab: Boolean = false,
    val sortMode: BeachSortMode = BeachSortMode.DISTANCE,
    val groupByRegion: Boolean = false,
    val isLoading: Boolean = true,
)

class FavoritesViewModel(
    private val repository: BeachRepository,
) : ViewModel() {

    private val sortFlow = MutableStateFlow(BeachSortMode.DISTANCE)
    private val groupByRegionFlow = MutableStateFlow(false)
    private val showUserAddedTabFlow = MutableStateFlow(false)

    val uiState: StateFlow<FavoritesUiState> = combine(
        repository.observeFavorites(),
        repository.observeUserAddedBeaches(),
        combine(repository.observeVisitedCount(), repository.observeTotalBeachCount(), ::Pair),
        combine(sortFlow, groupByRegionFlow, showUserAddedTabFlow, ::Triple),
    ) { favorites, userAdded, (visitedCount, totalCount), (sortMode, groupByRegion, showUserAdded) ->
        val activeList = if (showUserAdded) userAdded else favorites
        FavoritesUiState(
            beaches = activeList.sortedByMode(sortMode),
            favoritesCount = favorites.size,
            userAddedCount = userAdded.size,
            visitedCount = visitedCount,
            totalBeachCount = totalCount,
            showUserAddedTab = showUserAdded,
            sortMode = sortMode,
            groupByRegion = groupByRegion,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState(),
    )

    fun selectTab(userAdded: Boolean) {
        showUserAddedTabFlow.value = userAdded
    }

    fun onSortChange(sortMode: BeachSortMode) {
        sortFlow.value = sortMode
    }

    fun toggleGroupByRegion() {
        groupByRegionFlow.value = !groupByRegionFlow.value
    }

    fun toggleFavorite(beachId: Int, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(beachId, currentFavorite)
        }
    }

    suspend fun exportBackupJson(): Pair<String, Int> =
        repository.exportBackupJson()

    suspend fun exportFullBackupZip(outputStream: OutputStream): BackupStats =
        repository.exportFullBackupZip(outputStream)

    suspend fun importBackupJson(rawJson: String): Int =
        repository.importBackupJson(rawJson)

    suspend fun importAutoBackup(inputStream: InputStream, photosDir: File): BackupStats =
        repository.importAutoBackup(inputStream, photosDir)

    suspend fun exportCustomBeachesJson(): Pair<String, Int> =
        repository.exportCustomBeachesJson()

    suspend fun importCustomBeachesJson(rawJson: String): Int =
        repository.importCustomBeachesJson(rawJson)

    class Factory(
        private val repository: BeachRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FavoritesViewModel(repository) as T
    }
}
