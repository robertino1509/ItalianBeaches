package net.robertoaiello.spiagge_italia_v2.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Cabin
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Nightlife
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsBar
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCategory
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.MapLibreBeachMap
import net.robertoaiello.spiagge_italia_v2.ui.theme.FavoriteCoral
import org.maplibre.android.geometry.LatLng
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeachDetailScreen(
    viewModel: BeachDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val detail = state.beachWithDistance
    val beach = detail?.beach

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = beach?.name ?: stringResource(R.string.app_name),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    if (beach != null) {
                        IconButton(onClick = { ExternalIntents.shareBeach(context, beach) }) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.action_share),
                            )
                        }
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                imageVector = if (beach.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (beach.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite,
                                ),
                                tint = if (beach.isFavorite) FavoriteCoral else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (state.isLoading || detail == null || beach == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val tabTitles = listOf(
            R.string.tab_description,
            R.string.tab_details,
            R.string.tab_weather,
            R.string.tab_map,
            R.string.tab_nearby,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            BeachHeroHeader(
                detail = detail,
                onNavigate = {
                    ExternalIntents.openNavigation(context, beach.latitude, beach.longitude, beach.name)
                },
            )

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
            ) {
                tabTitles.forEachIndexed { index, titleRes ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(stringResource(titleRes)) },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (selectedTab) {
                    0 -> DescriptionTab(detail = detail)
                    1 -> DetailsTab(detail = detail)
                    2 -> WeatherTab(
                        weatherState = state.weatherState,
                        onRetry = { viewModel.loadWeather(forceRefresh = true) },
                    )
                    3 -> MapTab(beach = beach)
                    4 -> NearbyTab(beach = beach)
                }
            }
        }
    }
}

@Composable
private fun BeachHeroHeader(
    detail: BeachWithDistance,
    onNavigate: () -> Unit,
) {
    val beach = detail.beach
    val context = LocalContext.current
    val imageModel = if (beach.thumbnailAsset.isNotEmpty()) {
        "file:///android_asset/${beach.thumbnailAsset}"
    } else {
        R.drawable.img_default
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageModel)
                .crossfade(true)
                .build(),
            contentDescription = beach.name,
            placeholder = painterResource(R.drawable.img_default),
            error = painterResource(R.drawable.img_default),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = beach.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildString {
                    append("${beach.province} · ${beach.regionName}")
                    if (detail.distanceKm != null) {
                        append(" · ")
                        append(stringResource(R.string.distance_km, detail.distanceKm))
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(onClick = onNavigate) {
                Icon(Icons.Outlined.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_navigate))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DescriptionTab(detail: BeachWithDistance) {
    val beach = detail.beach
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (beach.type.isNotBlank()) {
                AssistChip(
                    onClick = {},
                    leadingIcon = {
                        Icon(Icons.Outlined.BeachAccess, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(beach.type) },
                )
            }
            if (beach.management.isNotBlank()) {
                AssistChip(
                    onClick = {},
                    label = { Text(beach.management) },
                )
            }
            if (beach.crowding.isNotBlank()) {
                AssistChip(
                    onClick = {},
                    leadingIcon = {
                        Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(localizedCrowding(beach.crowding)) },
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                text = beach.description.ifBlank { stringResource(R.string.detail_not_available) },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun DetailsTab(detail: BeachWithDistance) {
    val beach = detail.beach
    val context = LocalContext.current
    val coordsText = String.format(Locale.US, "%.5f, %.5f", beach.latitude, beach.longitude)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                DetailRow(stringResource(R.string.detail_region), beach.regionName)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(stringResource(R.string.detail_province), beach.province)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(
                    stringResource(R.string.detail_distance),
                    detail.distanceKm?.let { stringResource(R.string.distance_km, it) }
                        ?: stringResource(R.string.detail_distance_unavailable),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(stringResource(R.string.detail_type), beach.type.ifBlank { stringResource(R.string.detail_not_available) })
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(stringResource(R.string.detail_management), beach.management.ifBlank { stringResource(R.string.detail_not_available) })
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(stringResource(R.string.detail_crowding), localizedCrowding(beach.crowding))
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow(stringResource(R.string.detail_services), beach.services.ifBlank { stringResource(R.string.detail_not_available) })
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.detail_coordinates),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = coordsText,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText(beach.name, coordsText))
                            Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy_coordinates),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun localizedCrowding(raw: String): String =
    when {
        raw.equals("Alta", ignoreCase = true) -> stringResource(R.string.crowding_high)
        raw.equals("Media", ignoreCase = true) -> stringResource(R.string.crowding_medium)
        raw.equals("Bassa", ignoreCase = true) -> stringResource(R.string.crowding_low)
        else -> raw.ifBlank { stringResource(R.string.detail_not_available) }
    }

@Composable
private fun WeatherTab(
    weatherState: WeatherUiState,
    onRetry: () -> Unit,
) {
    when (weatherState) {
        is WeatherUiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text(stringResource(R.string.weather_loading))
            }
        }
        is WeatherUiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.weather_error),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.weather_retry))
                }
            }
        }
        is WeatherUiState.Success -> {
            WeatherContent(weather = weatherState.weather, onRefresh = onRetry)
        }
    }
}

@Composable
private fun WeatherContent(
    weather: WeatherInfo,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(
                        imageVector = weatherIcon(weather.condition.category, weather.isDay),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(40.dp),
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${weather.temperatureCelsius}°C",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = stringResource(weather.condition.labelRes),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val extra = buildList {
                        weather.apparentTemperatureCelsius?.let {
                            add(stringResource(R.string.weather_feels_like, it))
                        }
                        if (weather.tempMinCelsius != null && weather.tempMaxCelsius != null) {
                            add(stringResource(R.string.weather_min_max, weather.tempMinCelsius, weather.tempMaxCelsius))
                        }
                    }.joinToString(" · ")
                    if (extra.isNotEmpty()) {
                        Text(
                            text = extra,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.weather_refresh),
                    )
                }
            }
        }

        val metrics = buildList {
            weather.humidityPercent?.let {
                add(Triple(Icons.Outlined.WaterDrop, stringResource(R.string.weather_humidity), "$it %"))
            }
            weather.windSpeedKmh?.let { speed ->
                val dir = weather.windDirection?.let { " $it" }.orEmpty()
                add(Triple(Icons.Outlined.Air, stringResource(R.string.weather_wind), "$speed km/h$dir"))
            }
            weather.pressureHpa?.let {
                add(Triple(Icons.Outlined.Compress, stringResource(R.string.weather_pressure), "$it hPa"))
            }
            weather.visibilityKm?.let {
                add(Triple(Icons.Outlined.Visibility, stringResource(R.string.weather_visibility), stringResource(R.string.visibility_km, it)))
            }
            weather.sunriseTime?.let {
                add(Triple(Icons.Outlined.WbSunny, stringResource(R.string.weather_sunrise), it))
            }
            weather.sunsetTime?.let {
                add(Triple(Icons.Outlined.WbTwilight, stringResource(R.string.weather_sunset), it))
            }
        }

        metrics.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { (icon, label, value) ->
                    ElevatedCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Text(
            text = stringResource(R.string.weather_attribution),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

private fun weatherIcon(category: WeatherCategory, isDay: Boolean): ImageVector =
    when (category) {
        WeatherCategory.CLEAR -> if (isDay) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay
        WeatherCategory.PARTLY_CLOUDY -> Icons.Outlined.Cloud
        WeatherCategory.CLOUDY -> Icons.Outlined.Cloud
        WeatherCategory.FOG -> Icons.Outlined.Cloud
        WeatherCategory.RAIN -> Icons.Outlined.Grain
        WeatherCategory.SNOW -> Icons.Outlined.AcUnit
        WeatherCategory.THUNDERSTORM -> Icons.Outlined.Thunderstorm
    }

@Composable
private fun MapTab(beach: Beach) {
    val context = LocalContext.current
    val singleBeachList = remember(beach) { listOf(beach) }

    Column(modifier = Modifier.fillMaxSize()) {
        MapLibreBeachMap(
            beaches = singleBeachList,
            initialCenter = LatLng(beach.latitude, beach.longitude),
            initialZoom = 14.0,
            selectedBeachId = beach.id,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    ExternalIntents.openMapLocation(context, beach.latitude, beach.longitude, beach.name)
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_open_in_maps))
            }
            Button(
                onClick = {
                    ExternalIntents.openNavigation(context, beach.latitude, beach.longitude, beach.name)
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_navigate))
            }
        }
    }
}

private data class NearbyCategory(
    val labelRes: Int,
    val icon: ImageVector,
)

@Composable
private fun NearbyTab(beach: Beach) {
    val context = LocalContext.current
    val categories = remember {
        listOf(
            NearbyCategory(R.string.service_hotels, Icons.Outlined.Hotel),
            NearbyCategory(R.string.service_resorts, Icons.Outlined.HomeWork),
            NearbyCategory(R.string.service_camping, Icons.Outlined.Cabin),
            NearbyCategory(R.string.service_spa, Icons.Outlined.Spa),
            NearbyCategory(R.string.service_bars, Icons.Outlined.LocalBar),
            NearbyCategory(R.string.service_restaurants, Icons.Outlined.Restaurant),
            NearbyCategory(R.string.service_pubs, Icons.Outlined.SportsBar),
            NearbyCategory(R.string.service_nightlife, Icons.Outlined.Nightlife),
            NearbyCategory(R.string.service_shops, Icons.Outlined.ShoppingBag),
            NearbyCategory(R.string.service_transport, Icons.Outlined.DirectionsBus),
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.nearby_subtitle, beach.name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(categories) { item ->
                val label = stringResource(item.labelRes)
                ElevatedCard(
                    onClick = {
                        ExternalIntents.searchNearbyInMaps(
                            context,
                            beach.latitude,
                            beach.longitude,
                            label,
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
