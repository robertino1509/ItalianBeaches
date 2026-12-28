package net.robertoaiello.spiagge_italia_v2.ui.regions

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachCard
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachFiltersBottomSheet
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachSortButton
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachThumbnailImage
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.HeaderQuickFilterBar
import net.robertoaiello.spiagge_italia_v2.ui.components.MapLibreBeachMap
import net.robertoaiello.spiagge_italia_v2.ui.theme.seaHeaderBrush
import org.maplibre.android.geometry.LatLng
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionBeachesScreen(
    viewModel: RegionBeachesViewModel,
    onBack: () -> Unit,
    onBeachClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onFavoriteAdded: () -> Unit = {},
    onVisitedAdded: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var showMap by remember { mutableStateOf(false) }
    var selectedBeachId by remember { mutableStateOf<Int?>(null) }
    var showFiltersSheet by remember { mutableStateOf(false) }

    val beachesOnly = remember(state.beaches) {
        state.beaches.map { it.beach }
    }
    val selectedBeach = remember(state.beaches, selectedBeachId) {
        selectedBeachId?.let { id -> state.beaches.firstOrNull { it.beach.id == id } }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(seaHeaderBrush(darkTheme))
                    .statusBarsPadding(),
            ) {
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color.White,
                            )
                        }
                        Text(
                            text = state.region?.name ?: stringResource(R.string.nav_regions),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(stringResource(R.string.search_placeholder)) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.query.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                            ),
                        )
                        IconButton(onClick = { showMap = !showMap }) {
                            Icon(
                                imageVector = if (showMap) {
                                    Icons.AutoMirrored.Outlined.FormatListBulleted
                                } else {
                                    Icons.Outlined.Map
                                },
                                contentDescription = stringResource(
                                    if (showMap) R.string.view_list else R.string.view_map,
                                ),
                                tint = Color.White,
                            )
                        }
                    }
                } else {
                    TopAppBar(
                        title = { Text(state.region?.name ?: stringResource(R.string.nav_regions)) },
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White,
                        ),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { showMap = !showMap }) {
                                Icon(
                                    imageVector = if (showMap) {
                                        Icons.AutoMirrored.Outlined.FormatListBulleted
                                    } else {
                                        Icons.Outlined.Map
                                    },
                                    contentDescription = stringResource(
                                        if (showMap) R.string.view_list else R.string.view_map,
                                    ),
                                )
                            }
                        },
                    )

                    OutlinedTextField(
                        value = state.query,
                        onValueChange = viewModel::onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        placeholder = { Text(stringResource(R.string.search_placeholder)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                        ),
                    )
                }

                HeaderQuickFilterBar(
                    selectedFilter = state.selectedFilter,
                    weatherSeaFilter = state.weatherSeaFilter,
                    onFilterSelected = viewModel::onFilterChange,
                    onWeatherSeaFilterSelected = viewModel::onWeatherSeaFilterChange,
                    onOpenAllFilters = { showFiltersSheet = true },
                    modifier = Modifier.padding(bottom = if (isLandscape) 6.dp else 10.dp),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.isWeatherFiltering) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.weatherSeaFilter != WeatherSeaFilter.NONE) {
                Text(
                    text = stringResource(R.string.weather_filter_top20_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                )
            }

            if (!isLandscape) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    SegmentedButton(
                        selected = !showMap,
                        onClick = { showMap = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            SegmentedButtonDefaults.Icon(active = !showMap) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    ) {
                        Text(stringResource(R.string.view_list))
                    }
                    SegmentedButton(
                        selected = showMap,
                        onClick = { showMap = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            SegmentedButtonDefaults.Icon(active = showMap) {
                                Icon(
                                    imageVector = Icons.Outlined.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    ) {
                        Text(stringResource(R.string.view_map))
                    }
                }
            }

            if (!showMap) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.beaches_count, state.beaches.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BeachSortButton(
                        sortMode = state.sortMode,
                        onSortSelected = viewModel::onSortChange,
                    )
                }

                if (state.regionTotalCount > 0 && state.regionVisitedCount > 0) {
                    RegionDiaryCard(
                        regionName = state.region?.name ?: "",
                        visitedCount = state.regionVisitedCount,
                        totalCount = state.regionTotalCount,
                        visitedFilterActive = state.selectedFilter == BeachFilter.VISITED,
                        onToggleVisitedFilter = {
                            val next = if (state.selectedFilter == BeachFilter.VISITED) {
                                BeachFilter.ALL
                            } else {
                                BeachFilter.VISITED
                            }
                            viewModel.onFilterChange(next)
                        },
                    )
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (showMap) {
                val regionLat = state.region?.latitude ?: 41.9
                val regionLon = state.region?.longitude ?: 12.5
                val regionZoom = (state.region?.zoom ?: 7.5).toDouble()

                Box(modifier = Modifier.fillMaxSize()) {
                    MapLibreBeachMap(
                        beaches = beachesOnly,
                        initialCenter = LatLng(regionLat, regionLon),
                        initialZoom = regionZoom,
                        selectedBeachId = selectedBeach?.beach?.id,
                        enableClustering = true,
                        onBeachClick = { id -> selectedBeachId = id },
                        modifier = Modifier.fillMaxSize(),
                    )

                    selectedBeach?.let { item ->
                        ElevatedCard(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(16.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BeachThumbnailImage(
                                        thumbnailAsset = item.beach.thumbnailAsset,
                                        hdUrl = item.beach.effectiveCoverUrl,
                                        contentDescription = item.beach.name,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.beach.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOf(item.beach.province, item.beach.type)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { selectedBeachId = null }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.photos_close),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            ExternalIntents.openNavigation(
                                                context = context,
                                                latitude = item.beach.latitude,
                                                longitude = item.beach.longitude,
                                                label = item.beach.name,
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Navigation,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_navigate))
                                    }
                                    Button(
                                        onClick = { onBeachClick(item.beach.id) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.map_view_details))
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (isLandscape) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    gridItems(state.beaches, key = { it.beach.id }) { item ->
                        val weatherBadge = if (state.weatherSeaFilter != WeatherSeaFilter.NONE) {
                            state.weatherSnapshots[item.beach.id]?.let { w ->
                                val wave = w.marine?.waveHeightMeters
                                if (wave != null) {
                                    String.format(Locale.US, "%d°C · %.1fm", w.temperatureCelsius, wave)
                                } else {
                                    "${w.temperatureCelsius}°C"
                                }
                            }
                        } else {
                            null
                        }
                        BeachCard(
                            item = item,
                            onClick = { onBeachClick(item.beach.id) },
                            onToggleFavorite = {
                                if (!item.beach.isFavorite) onFavoriteAdded()
                                viewModel.toggleFavorite(item.beach.id, item.beach.isFavorite)
                            },
                            onToggleVisited = {
                                if (!item.beach.isVisited) onVisitedAdded()
                                viewModel.toggleVisited(item.beach.id, item.beach.isVisited)
                            },
                            weatherBadge = weatherBadge,
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.beaches, key = { it.beach.id }) { item ->
                        val weatherBadge = if (state.weatherSeaFilter != WeatherSeaFilter.NONE) {
                            state.weatherSnapshots[item.beach.id]?.let { w ->
                                val wave = w.marine?.waveHeightMeters
                                if (wave != null) {
                                    String.format(Locale.US, "%d°C · %.1fm", w.temperatureCelsius, wave)
                                } else {
                                    "${w.temperatureCelsius}°C"
                                }
                            }
                        } else {
                            null
                        }
                        BeachCard(
                            item = item,
                            onClick = { onBeachClick(item.beach.id) },
                            onToggleFavorite = {
                                if (!item.beach.isFavorite) onFavoriteAdded()
                                viewModel.toggleFavorite(item.beach.id, item.beach.isFavorite)
                            },
                            onToggleVisited = {
                                if (!item.beach.isVisited) onVisitedAdded()
                                viewModel.toggleVisited(item.beach.id, item.beach.isVisited)
                            },
                            weatherBadge = weatherBadge,
                        )
                    }
                }
            }
        }
    }

    if (showFiltersSheet) {
        BeachFiltersBottomSheet(
            selectedFilter = state.selectedFilter,
            weatherSeaFilter = state.weatherSeaFilter,
            sortMode = state.sortMode,
            onFilterSelected = viewModel::onFilterChange,
            onWeatherSeaFilterSelected = viewModel::onWeatherSeaFilterChange,
            onSortSelected = viewModel::onSortChange,
            onReset = viewModel::resetFilters,
            onDismiss = { showFiltersSheet = false },
        )
    }
}

@Composable
private fun RegionDiaryCard(
    regionName: String,
    visitedCount: Int,
    totalCount: Int,
    visitedFilterActive: Boolean,
    onToggleVisitedFilter: () -> Unit,
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val progress = (visitedCount.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val pctText = String.format(Locale.US, "%.1f%%", progress * 100f)

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.diary_region_title, regionName),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "$visitedCount / $totalCount · $pctText",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                FilterChip(
                    selected = visitedFilterActive,
                    onClick = onToggleVisitedFilter,
                    label = { Text(stringResource(R.string.filter_visited_only)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}
