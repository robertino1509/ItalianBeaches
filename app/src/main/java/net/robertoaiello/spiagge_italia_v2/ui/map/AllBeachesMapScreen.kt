package net.robertoaiello.spiagge_italia_v2.ui.map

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.local.ParkingSpotStorage
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachThumbnailImage
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.MapLibreBeachMap
import net.robertoaiello.spiagge_italia_v2.ui.components.ParkingSpotDialog
import net.robertoaiello.spiagge_italia_v2.ui.components.SeaTopAppBar
import net.robertoaiello.spiagge_italia_v2.ui.theme.FavoriteCoral
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterFreeSeafoam
import org.maplibre.android.geometry.LatLng

@Composable
fun AllBeachesMapScreen(
    viewModel: AllBeachesMapViewModel,
    onBeachClick: (Int) -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFavoriteAdded: () -> Unit = {},
    onVisitedAdded: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showParkingDialog by remember { mutableStateOf(false) }
    var hasParkingSaved by remember { mutableStateOf(ParkingSpotStorage(context).load() != null) }
    val beachesOnly = remember(state.visibleBeaches) {
        state.visibleBeaches.map { it.beach }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SeaTopAppBar(
                title = { Text(stringResource(R.string.nav_map)) },
                actions = {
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
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            MapLibreBeachMap(
                beaches = beachesOnly,
                initialCenter = LatLng(41.9, 12.5),
                initialZoom = 5.3,
                selectedBeachId = state.selectedBeach?.beach?.id,
                cameraTarget = state.cameraTarget,
                enableClustering = true,
                onBeachClick = { id -> viewModel.selectBeach(id) },
                modifier = Modifier.fillMaxSize(),
            )

            // Filter chip bar overlay
            val mapChipColors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                labelColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
            )
            val mapChipElevation = FilterChipDefaults.filterChipElevation(elevation = 4.dp)
            val mapChipBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

            LazyRow(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = state.favoritesOnly,
                        onClick = viewModel::toggleFavoritesOnly,
                        label = { Text(stringResource(R.string.filter_favorites_only)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (state.favoritesOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = mapChipColors,
                        elevation = mapChipElevation,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.favoritesOnly,
                            borderColor = mapChipBorderColor,
                        ),
                    )
                }
                item {
                    FilterChip(
                        selected = state.visitedOnly,
                        onClick = viewModel::toggleVisitedOnly,
                        label = { Text(stringResource(R.string.filter_visited_only)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (state.visitedOnly) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = mapChipColors,
                        elevation = mapChipElevation,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.visitedOnly,
                            borderColor = mapChipBorderColor,
                        ),
                    )
                }
                item {
                    FilterChip(
                        selected = state.selectedRegionId == null,
                        onClick = { viewModel.selectRegion(null) },
                        label = { Text(stringResource(R.string.map_all_regions)) },
                        colors = mapChipColors,
                        elevation = mapChipElevation,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.selectedRegionId == null,
                            borderColor = mapChipBorderColor,
                        ),
                    )
                }
                items(state.regions, key = { it.id }) { region ->
                    val selected = state.selectedRegionId == region.id
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectRegion(region) },
                        label = { Text(region.name) },
                        colors = mapChipColors,
                        elevation = mapChipElevation,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = mapChipBorderColor,
                        ),
                    )
                }
            }

            // My Location FAB
            FloatingActionButton(
                onClick = viewModel::centerOnUserLocation,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = if (state.selectedBeach != null) 188.dp else 16.dp,
                    ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = stringResource(R.string.map_my_location),
                )
            }

            // Selected beach preview card
            val selected = state.selectedBeach
            if (selected != null) {
                MapBeachPreviewCard(
                    item = selected,
                    onDetails = { onBeachClick(selected.beach.id) },
                    onNavigate = {
                        ExternalIntents.openNavigation(
                            context,
                            selected.beach.latitude,
                            selected.beach.longitude,
                            selected.beach.name,
                        )
                    },
                    onToggleFavorite = {
                        if (!selected.beach.isFavorite) onFavoriteAdded()
                        viewModel.toggleFavorite(selected.beach.id, selected.beach.isFavorite)
                    },
                    onToggleVisited = {
                        if (!selected.beach.isVisited) onVisitedAdded()
                        viewModel.toggleVisited(selected.beach.id, selected.beach.isVisited)
                    },
                    onDismiss = { viewModel.selectBeach(null) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                )
            }
        }
    }

    if (showParkingDialog) {
        ParkingSpotDialog(
            onDismiss = { showParkingDialog = false },
            onChanged = { hasParkingSaved = it },
        )
    }
}

@Composable
private fun MapBeachPreviewCard(
    item: BeachWithDistance,
    onDetails: () -> Unit,
    onNavigate: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleVisited: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val beach = item.beach

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BeachThumbnailImage(
                    thumbnailAsset = beach.thumbnailAsset,
                    hdUrl = beach.effectiveCoverUrl,
                    contentDescription = beach.name,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = beach.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildString {
                        append("${beach.province} · ${beach.regionName}")
                        if (item.distanceKm != null) {
                            append(" · ")
                            append(stringResource(R.string.distance_km, item.distanceKm))
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (beach.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (beach.isFavorite) FavoriteCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleVisited) {
                    Icon(
                        imageVector = if (beach.isVisited) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                        contentDescription = stringResource(R.string.action_mark_visited),
                        tint = if (beach.isVisited) FilterFreeSeafoam else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onNavigate,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_navigate))
                }
                Button(
                    onClick = onDetails,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.map_view_details))
                }
            }
        }
    }
}
