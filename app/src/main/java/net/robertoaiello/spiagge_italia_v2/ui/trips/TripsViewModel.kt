package net.robertoaiello.spiagge_italia_v2.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.TripSummary
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.beachDayScore
import net.robertoaiello.spiagge_italia_v2.domain.model.forDayOffset
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class ProposedTripStop(
    val dayIndex: Int,
    val item: BeachWithDistance,
    val weather: WeatherInfo?,
    val score: Int,
)

data class TripProposal(
    val regionLabel: String,
    val days: Int,
    val stops: List<ProposedTripStop>,
)

data class TripsUiState(
    val trips: List<TripSummary> = emptyList(),
    val regions: List<Region> = emptyList(),
    val isGeneratingProposal: Boolean = false,
    val proposal: TripProposal? = null,
    val isLoading: Boolean = true,
)

class TripsViewModel(
    private val repository: BeachRepository,
) : ViewModel() {

    private val isGeneratingFlow = MutableStateFlow(false)
    private val proposalFlow = MutableStateFlow<TripProposal?>(null)

    val uiState: StateFlow<TripsUiState> = combine(
        repository.observeTripSummaries(),
        repository.observeRegions(),
        isGeneratingFlow,
        proposalFlow,
    ) { trips, regions, isGenerating, proposal ->
        TripsUiState(
            trips = trips,
            regions = regions,
            isGeneratingProposal = isGenerating,
            proposal = proposal,
            isLoading = false,
        )
    }.stateIn(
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

    fun generateProposal(
        regionId: Int?,
        regionLabel: String,
        days: Int,
        onEmpty: () -> Unit,
    ) {
        if (isGeneratingFlow.value) return
        val clampedDays = days.coerceIn(2, 5)
        viewModelScope.launch {
            isGeneratingFlow.value = true
            val rawPool = if (regionId != null) {
                repository.observeBeachesByRegion(regionId).first()
            } else {
                repository.observeAllBeaches().first()
                    .sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                    .take(40)
            }.filter { it.beach.id != 471 }

            if (rawPool.isEmpty()) {
                isGeneratingFlow.value = false
                onEmpty()
                return@launch
            }

            // Pick up to 14 well-spaced candidates
            val candidates = mutableListOf<BeachWithDistance>()
            for (item in rawPool) {
                val farEnough = candidates.none { existing ->
                    haversineKm(
                        existing.beach.latitude,
                        existing.beach.longitude,
                        item.beach.latitude,
                        item.beach.longitude,
                    ) < 1.5
                }
                if (farEnough || rawPool.size <= clampedDays * 2) {
                    candidates.add(item)
                }
                if (candidates.size >= 14) break
            }

            val weatherMap = coroutineScope {
                candidates.map { item ->
                    async {
                        val w = repository.getWeather(
                            latitude = item.beach.latitude,
                            longitude = item.beach.longitude,
                        ).getOrNull()
                        item.beach.id to w
                    }
                }.awaitAll().toMap()
            }

            val targetCount = minOf(clampedDays, candidates.size)
            val chosen = mutableListOf<Pair<BeachWithDistance, Int>>()
            val usedIds = mutableSetOf<Int>()
            for (dayIdx in 0 until targetCount) {
                val best = candidates
                    .filter { it.beach.id !in usedIds }
                    .maxByOrNull { item ->
                        val w = weatherMap[item.beach.id]?.forDayOffset(dayIdx)
                        w?.beachDayScore(item.distanceKm) ?: 50
                    } ?: break
                usedIds.add(best.beach.id)
                val sc = weatherMap[best.beach.id]?.forDayOffset(dayIdx)?.beachDayScore(best.distanceKm) ?: 50
                chosen.add(best to sc)
            }

            val orderedItems = orderStopsByNearestNeighbor(chosen.map { it.first })
            val scoreById = chosen.associate { it.first.beach.id to it.second }
            val stops = orderedItems.mapIndexed { idx, item ->
                val dayWeather = weatherMap[item.beach.id]?.forDayOffset(idx)
                ProposedTripStop(
                    dayIndex = idx + 1,
                    item = item,
                    weather = dayWeather,
                    score = scoreById[item.beach.id] ?: 50,
                )
            }

            isGeneratingFlow.value = false
            proposalFlow.value = TripProposal(
                regionLabel = regionLabel,
                days = stops.size,
                stops = stops,
            )
        }
    }

    fun removeProposedStop(beachId: Int) {
        val current = proposalFlow.value ?: return
        val remaining = current.stops.filterNot { it.item.beach.id == beachId }
            .mapIndexed { idx, stop -> stop.copy(dayIndex = idx + 1) }
        proposalFlow.value = if (remaining.isEmpty()) null else current.copy(days = remaining.size, stops = remaining)
    }

    fun dismissProposal() {
        proposalFlow.value = null
    }

    fun saveProposalAsTrip(
        title: String,
        dayLabelBuilder: (Int) -> String,
        onSaved: (Long) -> Unit,
    ) {
        val current = proposalFlow.value ?: return
        if (current.stops.isEmpty()) return
        viewModelScope.launch {
            val today = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L
            val tripId = repository.saveTrip(
                id = null,
                title = title.trim().ifBlank { current.regionLabel },
                startDateEpochMs = today,
                endDateEpochMs = today + (current.stops.size - 1) * dayMs,
                notes = "",
                coverPhotoPath = "",
            )
            current.stops.forEach { stop ->
                repository.addBeachToTrip(
                    tripId = tripId,
                    beachId = stop.item.beach.id,
                    note = dayLabelBuilder(stop.dayIndex),
                )
            }
            proposalFlow.value = null
            onSaved(tripId)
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

internal fun orderStopsByNearestNeighbor(beaches: List<BeachWithDistance>): List<BeachWithDistance> {
    if (beaches.size <= 2) return beaches
    val remaining = beaches.toMutableList()
    val start = remaining.minByOrNull { it.distanceKm ?: (it.beach.latitude * -1.0) } ?: return beaches
    remaining.remove(start)
    val ordered = mutableListOf(start)
    while (remaining.isNotEmpty()) {
        val last = ordered.last().beach
        val next = remaining.minByOrNull {
            haversineKm(last.latitude, last.longitude, it.beach.latitude, it.beach.longitude)
        } ?: break
        remaining.remove(next)
        ordered.add(next)
    }
    return ordered
}

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val dp = Math.toRadians(lat2 - lat1)
    val dl = Math.toRadians(lon2 - lon1)
    val a = sin(dp / 2).pow(2) + cos(p1) * cos(p2) * sin(dl / 2).pow(2)
    return 2.0 * r * asin(sqrt(a))
}
