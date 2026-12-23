package net.robertoaiello.spiagge_italia_v2.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cabin
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Nightlife
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsBar
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.MapLibreBeachMap
import org.maplibre.android.geometry.LatLng

@Composable
internal fun MapTab(beach: Beach) {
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
internal fun NearbyTab(beach: Beach) {
    val context = LocalContext.current
    val categories = remember {
        listOf(
            NearbyCategory(R.string.service_parking, Icons.Outlined.LocalParking),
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
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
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
