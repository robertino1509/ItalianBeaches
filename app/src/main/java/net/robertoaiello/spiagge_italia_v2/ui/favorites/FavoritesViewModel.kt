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
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.local.BackupStats
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachSortMode
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.ItalianSeaMapper
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.sortedByMode
import java.io.File
import java.io.InputStream
import java.io.OutputStream

enum class FavoritesTab {
    SAVED,
    VISITED,
    USER_ADDED,
}

enum class PersonalSubFilter {
    ALL,
    ADDED,
    EDITED,
}

data class VisitedRegionStat(
    val regionName: String,
    val visitedCount: Int,
    val totalCount: Int,
)

data class FavoritesUiState(
    val beaches: List<BeachWithDistance> = emptyList(),
    val favoritesCount: Int = 0,
    val visitedCount: Int = 0,
    val userAddedCount: Int = 0,
    val totalBeachCount: Int = 0,
    val exploredSeasCount: Int = 0,
    val selectedTab: FavoritesTab = FavoritesTab.SAVED,
    val personalSubFilter: PersonalSubFilter = PersonalSubFilter.ALL,
    val visitedRegionStats: List<VisitedRegionStat> = emptyList(),
    val selectedVisitedRegion: String? = null,
    val sortMode: BeachSortMode = BeachSortMode.DISTANCE,
    val groupByRegion: Boolean = false,
    val groupVisitedByYear: Boolean = false,
    val isLoading: Boolean = true,
)

class FavoritesViewModel(
    private val repository: BeachRepository,
) : ViewModel() {

    private val sortFlow = MutableStateFlow(BeachSortMode.DISTANCE)
    private val groupByRegionFlow = MutableStateFlow(false)
    private val groupByYearFlow = MutableStateFlow(false)
    private val selectedTabFlow = MutableStateFlow(FavoritesTab.SAVED)
    private val selectedVisitedRegionFlow = MutableStateFlow<String?>(null)
    private val personalSubFilterFlow = MutableStateFlow(PersonalSubFilter.ALL)

    private data class FavoritesLists(
        val favorites: List<BeachWithDistance>,
        val visited: List<BeachWithDistance>,
        val personal: List<BeachWithDistance>,
        val regions: List<Region>,
        val totalCount: Int,
    )

    private data class FavoritesFilters(
        val sortMode: BeachSortMode,
        val groupByRegion: Boolean,
        val groupByYear: Boolean,
        val selectedTab: FavoritesTab,
        val selectedVisitedRegion: String?,
        val personalSubFilter: PersonalSubFilter,
    )

    val uiState: StateFlow<FavoritesUiState> = combine(
        combine(
            repository.observeFavorites(),
            repository.observeVisitedBeaches(),
            repository.observePersonalBeaches(),
            repository.observeRegions(),
            repository.observeTotalBeachCount(),
            ::FavoritesLists,
        ),
        combine(
            combine(sortFlow, groupByRegionFlow, groupByYearFlow, ::Triple),
            combine(selectedTabFlow, selectedVisitedRegionFlow, personalSubFilterFlow, ::Triple),
        ) { (sort, grpRegion, grpYear), (tab, visRegion, pSub) ->
            FavoritesFilters(sort, grpRegion, grpYear, tab, visRegion, pSub)
        },
    ) { lists, filters ->
        val regionTotalByName = lists.regions.associate { it.name.lowercase() to it.beachCount }
        val regionStats = lists.visited
            .groupingBy { it.beach.regionName }
            .eachCount()
            .entries
            .map { (region, visitedInRegion) ->
                val totalInRegion = regionTotalByName[region.lowercase()] ?: visitedInRegion
                VisitedRegionStat(
                    regionName = region,
                    visitedCount = visitedInRegion,
                    totalCount = totalInRegion,
                )
            }
            .sortedWith(
                compareByDescending<VisitedRegionStat> { it.visitedCount }
                    .thenBy { it.regionName },
            )

        val exploredSeas = lists.visited
            .map { ItalianSeaMapper.seaNameRes(it.beach) }
            .filter { it != R.string.sea_lake }
            .distinct()
            .size

        val validSelectedRegion = filters.selectedVisitedRegion?.takeIf { selected ->
            regionStats.any { it.regionName == selected }
        }

        val activeList = when (filters.selectedTab) {
            FavoritesTab.SAVED -> lists.favorites
            FavoritesTab.VISITED -> if (validSelectedRegion != null) {
                lists.visited.filter { it.beach.regionName == validSelectedRegion }
            } else {
                lists.visited
            }
            FavoritesTab.USER_ADDED -> when (filters.personalSubFilter) {
                PersonalSubFilter.ALL -> lists.personal
                PersonalSubFilter.ADDED -> lists.personal.filter { it.beach.isUserAdded }
                PersonalSubFilter.EDITED -> lists.personal.filter { it.beach.isCatalogCustomized }
            }
        }

        FavoritesUiState(
            beaches = activeList.sortedByMode(filters.sortMode),
            favoritesCount = lists.favorites.size,
            visitedCount = lists.visited.size,
            userAddedCount = lists.personal.size,
            totalBeachCount = lists.totalCount,
            exploredSeasCount = exploredSeas,
            selectedTab = filters.selectedTab,
            personalSubFilter = filters.personalSubFilter,
            visitedRegionStats = regionStats,
            selectedVisitedRegion = validSelectedRegion,
            sortMode = filters.sortMode,
            groupByRegion = filters.groupByRegion,
            groupVisitedByYear = filters.groupByYear,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState(),
    )

    fun selectTab(tab: FavoritesTab) {
        selectedTabFlow.value = tab
    }

    fun togglePersonalSubFilter(subFilter: PersonalSubFilter) {
        personalSubFilterFlow.value = if (personalSubFilterFlow.value == subFilter) {
            PersonalSubFilter.ALL
        } else {
            subFilter
        }
    }

    fun toggleVisitedRegion(regionName: String?) {
        selectedVisitedRegionFlow.value = if (regionName == null || selectedVisitedRegionFlow.value == regionName) {
            null
        } else {
            regionName
        }
    }

    fun onSortChange(sortMode: BeachSortMode) {
        sortFlow.value = sortMode
    }

    fun toggleGroupByRegion() {
        val next = !groupByRegionFlow.value
        groupByRegionFlow.value = next
        if (next) groupByYearFlow.value = false
    }

    fun toggleGroupByYear() {
        val next = !groupByYearFlow.value
        groupByYearFlow.value = next
        if (next) groupByRegionFlow.value = false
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
