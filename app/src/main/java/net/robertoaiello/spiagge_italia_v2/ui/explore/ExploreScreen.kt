package net.robertoaiello.spiagge_italia_v2.ui.explore

import android.Manifest
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.local.ParkingSpotStorage
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachCard
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachFiltersBottomSheet
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachSortButton
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachThumbnailImage
import net.robertoaiello.spiagge_italia_v2.ui.components.HeaderQuickFilterBar
import net.robertoaiello.spiagge_italia_v2.ui.components.ParkingSpotDialog
import net.robertoaiello.spiagge_italia_v2.ui.theme.seaHeaderBrush
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    onBeachClick: (Int) -> Unit,
    onInfoClick: () -> Unit,
    onAddBeachClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFavoriteAdded: () -> Unit = {},
    onVisitedAdded: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var showFiltersSheet by remember { mutableStateOf(false) }
    var showParkingDialog by remember { mutableStateOf(false) }
    var hasParkingSaved by remember { mutableStateOf(ParkingSpotStorage(context).load() != null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onLocationPermissionResult()
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddBeachClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.add_beach_title),
                )
            }
        },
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
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(stringResource(R.string.search_placeholder)) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.query.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                        )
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
                        IconButton(
                            enabled = !state.isRecommending,
                            onClick = {
                                viewModel.recommendBestBeachToday {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.recommend_today_unavailable),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = stringResource(R.string.action_recommend_today),
                                tint = Color.White,
                            )
                        }
                        if (state.hasLocationPermission) {
                            IconButton(onClick = { viewModel.onLocationPermissionResult() }) {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = stringResource(R.string.location_refresh),
                                    tint = Color.White,
                                )
                            }
                        }
                        IconButton(onClick = { showParkingDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = stringResource(R.string.parking_action_cd),
                                tint = if (hasParkingSaved) Color(0xFFFFD54F) else Color.White,
                            )
                        }
                        IconButton(onClick = onInfoClick) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.nav_info),
                                tint = Color.White,
                            )
                        }
                    }
                } else {
                    TopAppBar(
                        title = { Text(stringResource(R.string.app_name)) },
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White,
                        ),
                        actions = {
                            IconButton(
                                enabled = !state.isRecommending,
                                onClick = {
                                    viewModel.recommendBestBeachToday {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.recommend_today_unavailable),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = stringResource(R.string.action_recommend_today),
                                )
                            }
                            if (state.hasLocationPermission) {
                                IconButton(onClick = { viewModel.onLocationPermissionResult() }) {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = stringResource(R.string.location_refresh),
                                    )
                                }
                            }
                            IconButton(onClick = { showParkingDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.DirectionsCar,
                                    contentDescription = stringResource(R.string.parking_action_cd),
                                    tint = if (hasParkingSaved) Color(0xFFFFD54F) else Color.White,
                                )
                            }
                            IconButton(onClick = onInfoClick) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = stringResource(R.string.nav_info),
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
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            if (state.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                    )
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
            if (state.isWeatherFiltering || state.isRecommending) {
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

            if (!state.hasLocationPermission) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.location_banner_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = stringResource(R.string.location_banner_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        TextButton(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                    ),
                                )
                            },
                        ) {
                            Text(stringResource(R.string.location_banner_action))
                        }
                    }
                }
            }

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

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.beaches.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(48.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.empty_search_title),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.empty_search_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                else -> {
                    if (isLandscape) {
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

    if (showParkingDialog) {
        ParkingSpotDialog(
            onDismiss = { showParkingDialog = false },
            onChanged = { hasParkingSaved = it },
        )
    }

    if (state.recommendations.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRecommendation,
            title = { Text(stringResource(R.string.recommend_today_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val dayFormatter = remember { SimpleDateFormat("EEE d", Locale.getDefault()) }
                        for (offset in 0..4) {
                            val label = when (offset) {
                                0 -> stringResource(R.string.recommend_day_today)
                                1 -> stringResource(R.string.recommend_day_tomorrow)
                                else -> {
                                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
                                    dayFormatter.format(cal.time)
                                }
                            }
                            FilterChip(
                                selected = state.selectedRecommendDayOffset == offset,
                                onClick = { viewModel.recommendBestBeachToday(dayOffset = offset) },
                                label = { Text(label) },
                            )
                        }
                    }
                    if (state.isRecommending) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Text(
                        text = stringResource(R.string.recommend_today_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.recommendations.forEachIndexed { index, rec ->
                        val beach = rec.item.beach
                        val weatherLabel = stringResource(rec.weather.condition.labelRes)
                        val marine = rec.weather.marine
                        val seaSummary = marine?.waveHeightMeters?.let { wave ->
                            val stateText = stringResource(recommendationSeaStateRes(wave))
                            val waterPart = marine.seaSurfaceTempCelsius?.let { temp ->
                                String.format(Locale.US, " · %.0f°C", temp)
                            }.orEmpty()
                            String.format(Locale.US, "%s (%.1fm)%s", stateText, wave, waterPart)
                        }
                        val (podiumColor, podiumLabel) = when (index) {
                            0 -> Color(0xFFD4AF37) to "🥇 #1"
                            1 -> Color(0xFF78909C) to "🥈 #2"
                            2 -> Color(0xFFB87333) to "🥉 #3"
                            else -> MaterialTheme.colorScheme.secondary to "#${index + 1}"
                        }
                        ElevatedCard(
                            onClick = {
                                viewModel.dismissRecommendation()
                                onBeachClick(beach.id)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box {
                                    BeachThumbnailImage(
                                        thumbnailAsset = beach.thumbnailAsset,
                                        hdUrl = beach.effectiveCoverUrl,
                                        contentDescription = beach.name,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = podiumColor,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(2.dp),
                                    ) {
                                        Text(
                                            text = podiumLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = beach.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = buildString {
                                            append(beach.province)
                                            if (rec.item.distanceKm != null) {
                                                append(" · ")
                                                append(stringResource(R.string.distance_km, rec.item.distanceKm))
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "$weatherLabel · ${rec.weather.temperatureCelsius}°C",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (seaSummary != null) {
                                        Text(
                                            text = "${stringResource(R.string.section_marine_conditions)}: $seaSummary",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                    val wave = marine?.waveHeightMeters
                                    if (wave != null && wave >= 0.5) {
                                        val isRough = wave >= 1.25
                                        val bg = if (isRough) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                                        val fg = if (isRough) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = bg,
                                            modifier = Modifier.padding(top = 2.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.WarningAmber,
                                                    contentDescription = null,
                                                    tint = fg,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = stringResource(
                                                        if (isRough) R.string.sea_alert_rough else R.string.sea_alert_moderate,
                                                        wave,
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = fg,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissRecommendation) {
                    Text(stringResource(R.string.photos_close))
                }
            },
        )
    }
}

private fun recommendationSeaStateRes(waveHeightMeters: Double): Int =
    when {
        waveHeightMeters < 0.25 -> R.string.sea_state_calm
        waveHeightMeters < 0.5 -> R.string.sea_state_smooth
        waveHeightMeters < 1.25 -> R.string.sea_state_moderate
        waveHeightMeters < 2.5 -> R.string.sea_state_rough
        else -> R.string.sea_state_very_rough
    }
