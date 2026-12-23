package net.robertoaiello.spiagge_italia_v2.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachSortMode
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterAllOcean
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterBeachSand
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterCliffSlate
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterCoveTurquoise
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterFreeSeafoam
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterManagedCoral
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterRatedSun

@Composable
fun BeachFilterRow(
    selectedFilter: BeachFilter,
    onFilterSelected: (BeachFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = listOf(
        BeachFilter.ALL to R.string.filter_all,
        BeachFilter.BEACH to R.string.filter_beach,
        BeachFilter.COVE to R.string.filter_cove,
        BeachFilter.CLIFF to R.string.filter_cliff,
        BeachFilter.FREE to R.string.filter_free,
        BeachFilter.MANAGED to R.string.filter_managed,
        BeachFilter.RATED to R.string.filter_rated,
        BeachFilter.VISITED to R.string.filter_visited,
        BeachFilter.USER_ADDED to R.string.filter_user_added,
    )

    val darkTheme = isSystemInDarkTheme()

    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(filters, key = { it.first.name }) { (filter, labelRes) ->
            val accent = filterAccentColor(filter)
            val isSelected = selectedFilter == filter
            FilterChip(
                selected = isSelected,
                onClick = { onFilterSelected(filter) },
                label = { Text(stringResource(labelRes)) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = accent.copy(alpha = if (darkTheme) 0.22f else 0.12f),
                    labelColor = if (darkTheme) Color.White.copy(alpha = 0.92f) else accent,
                    selectedContainerColor = accent,
                    selectedLabelColor = Color.White,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = accent.copy(alpha = if (darkTheme) 0.50f else 0.40f),
                ),
            )
        }
    }
}

private fun filterAccentColor(filter: BeachFilter): Color =
    when (filter) {
        BeachFilter.ALL -> FilterAllOcean
        BeachFilter.BEACH -> FilterBeachSand
        BeachFilter.COVE -> FilterCoveTurquoise
        BeachFilter.CLIFF -> FilterCliffSlate
        BeachFilter.FREE -> FilterFreeSeafoam
        BeachFilter.MANAGED -> FilterManagedCoral
        BeachFilter.RATED -> FilterRatedSun
        BeachFilter.USER_ADDED -> FilterFreeSeafoam
        BeachFilter.VISITED -> FilterFreeSeafoam
    }

fun beachTypeAccentColor(typeRawEn: String): Color =
    when {
        typeRawEn.contains("Cove", ignoreCase = true) -> FilterCoveTurquoise
        typeRawEn.contains("Cliff", ignoreCase = true) -> FilterCliffSlate
        typeRawEn.contains("Beach", ignoreCase = true) ||
            typeRawEn.contains("Seafront", ignoreCase = true) -> FilterBeachSand
        else -> FilterAllOcean
    }

fun serviceBadgeAccentColor(service: String): Color {
    val lower = service.lowercase()
    return when {
        listOf("parcheg", "parking", "park", "auto").any { it in lower } -> FilterCliffSlate
        listOf("bar", "ristoran", "chiosc", "food", "caf", "tavola").any { it in lower } -> FilterManagedCoral
        listOf("ombrellon", "lettin", "stabiliment", "sunbed", "umbrella", "lido", "sdraio").any { it in lower } -> FilterBeachSand
        listOf("docc", "bagn", "wc", "toilet", "shower", "cabina").any { it in lower } -> FilterCoveTurquoise
        listOf("disabil", "access", "wheelchair", "pedana", "passerella").any { it in lower } -> FilterFreeSeafoam
        listOf("sport", "noleg", "surf", "sup", "kayak", "canoa", "barca", "boat", "diving", "pedal", "vela").any { it in lower } -> FilterAllOcean
        listOf("animal", "cani", "dog", "pet", "bau").any { it in lower } -> FilterRatedSun
        else -> {
            val palette = listOf(
                FilterAllOcean,
                FilterBeachSand,
                FilterCoveTurquoise,
                FilterCliffSlate,
                FilterFreeSeafoam,
                FilterManagedCoral,
            )
            val idx = (service.hashCode() and Int.MAX_VALUE) % palette.size
            palette[idx]
        }
    }
}

@Composable
fun HeaderQuickFilterBar(
    selectedFilter: BeachFilter,
    weatherSeaFilter: WeatherSeaFilter,
    onFilterSelected: (BeachFilter) -> Unit,
    onWeatherSeaFilterSelected: (WeatherSeaFilter) -> Unit,
    onOpenAllFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFilterCount = (if (selectedFilter != BeachFilter.ALL) 1 else 0) +
        (if (weatherSeaFilter != WeatherSeaFilter.NONE) 1 else 0)
    val primaryColor = MaterialTheme.colorScheme.primary

    val quickTypeFilters = listOf(
        BeachFilter.ALL to R.string.filter_all,
        BeachFilter.BEACH to R.string.filter_beach,
        BeachFilter.COVE to R.string.filter_cove,
        BeachFilter.CLIFF to R.string.filter_cliff,
    )

    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all_filters_button") {
            val hasActive = activeFilterCount > 0
            FilterChip(
                selected = hasActive,
                onClick = onOpenAllFilters,
                label = {
                    Text(
                        if (hasActive) {
                            stringResource(R.string.action_filters_count, activeFilterCount)
                        } else {
                            stringResource(R.string.action_filters)
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.16f),
                    labelColor = Color.White,
                    iconColor = Color.White,
                    selectedContainerColor = Color.White,
                    selectedLabelColor = primaryColor,
                    selectedLeadingIconColor = primaryColor,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = hasActive,
                    borderColor = Color.White.copy(alpha = 0.35f),
                ),
            )
        }

        item(key = "quick_weather_sunny_calm") {
            val selected = weatherSeaFilter == WeatherSeaFilter.SUNNY_AND_CALM
            FilterChip(
                selected = selected,
                onClick = { onWeatherSeaFilterSelected(WeatherSeaFilter.SUNNY_AND_CALM) },
                label = { Text(stringResource(R.string.weather_filter_sunny_calm)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.WbSunny,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.16f),
                    labelColor = Color.White,
                    iconColor = Color.White,
                    selectedContainerColor = Color.White,
                    selectedLabelColor = FilterCoveTurquoise,
                    selectedLeadingIconColor = FilterCoveTurquoise,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = Color.White.copy(alpha = 0.35f),
                ),
            )
        }

        items(quickTypeFilters, key = { it.first.name }) { (filter, labelRes) ->
            val accent = filterAccentColor(filter)
            val isSelected = selectedFilter == filter
            FilterChip(
                selected = isSelected,
                onClick = { onFilterSelected(filter) },
                label = { Text(stringResource(labelRes)) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.16f),
                    labelColor = Color.White,
                    selectedContainerColor = Color.White,
                    selectedLabelColor = accent,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = Color.White.copy(alpha = 0.35f),
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BeachFiltersBottomSheet(
    selectedFilter: BeachFilter,
    weatherSeaFilter: WeatherSeaFilter,
    sortMode: BeachSortMode,
    onFilterSelected: (BeachFilter) -> Unit,
    onWeatherSeaFilterSelected: (WeatherSeaFilter) -> Unit,
    onSortSelected: (BeachSortMode) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    val typeFilters = listOf(
        BeachFilter.ALL to R.string.filter_all,
        BeachFilter.BEACH to R.string.filter_beach,
        BeachFilter.COVE to R.string.filter_cove,
        BeachFilter.CLIFF to R.string.filter_cliff,
        BeachFilter.FREE to R.string.filter_free,
        BeachFilter.MANAGED to R.string.filter_managed,
        BeachFilter.RATED to R.string.filter_rated,
        BeachFilter.VISITED to R.string.filter_visited,
        BeachFilter.USER_ADDED to R.string.filter_user_added,
    )
    val weatherFilters = listOf(
        Triple(WeatherSeaFilter.NONE, R.string.weather_filter_any, null),
        Triple(WeatherSeaFilter.SUNNY, R.string.weather_filter_sunny, Icons.Outlined.WbSunny),
        Triple(WeatherSeaFilter.CALM_SEA, R.string.weather_filter_calm_sea, Icons.Outlined.Water),
        Triple(WeatherSeaFilter.SUNNY_AND_CALM, R.string.weather_filter_sunny_calm, Icons.Outlined.WbSunny),
    )
    val sortOptions = listOf(
        BeachSortMode.DISTANCE to R.string.sort_distance,
        BeachSortMode.RATING to R.string.sort_rating,
        BeachSortMode.NAME to R.string.sort_name,
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.action_filters),
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onReset) {
                    Text(stringResource(R.string.action_reset_filters))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.filter_section_type),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    typeFilters.forEach { (filter, labelRes) ->
                        val accent = filterAccentColor(filter)
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = accent.copy(alpha = if (darkTheme) 0.22f else 0.12f),
                                labelColor = if (darkTheme) Color.White.copy(alpha = 0.92f) else accent,
                                selectedContainerColor = accent,
                                selectedLabelColor = Color.White,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = accent.copy(alpha = if (darkTheme) 0.50f else 0.40f),
                            ),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.filter_section_weather),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    weatherFilters.forEach { (filter, labelRes, icon) ->
                        val selected = weatherSeaFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (filter == WeatherSeaFilter.NONE) {
                                    if (weatherSeaFilter != WeatherSeaFilter.NONE) {
                                        onWeatherSeaFilterSelected(weatherSeaFilter)
                                    }
                                } else {
                                    onWeatherSeaFilterSelected(filter)
                                }
                            },
                            label = { Text(stringResource(labelRes)) },
                            leadingIcon = icon?.let {
                                {
                                    Icon(
                                        imageVector = it,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.weather_filter_top20_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.filter_section_sort),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    sortOptions.forEach { (mode, labelRes) ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { onSortSelected(mode) },
                            label = { Text(stringResource(labelRes)) },
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_done))
            }
        }
    }
}

@Composable
fun BeachSortButton(
    sortMode: BeachSortMode,
    onSortSelected: (BeachSortMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        BeachSortMode.DISTANCE to R.string.sort_distance,
        BeachSortMode.RATING to R.string.sort_rating,
        BeachSortMode.NAME to R.string.sort_name,
    )
    val currentLabelRes = options.first { it.first == sortMode }.second

    Box(modifier = modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(stringResource(currentLabelRes)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (mode, labelRes) ->
                DropdownMenuItem(
                    text = { Text(stringResource(labelRes)) },
                    trailingIcon = {
                        if (mode == sortMode) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        onSortSelected(mode)
                        expanded = false
                    },
                )
            }
        }
    }
}
