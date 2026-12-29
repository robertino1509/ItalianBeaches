package net.robertoaiello.spiagge_italia_v2.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.ui.theme.FavoriteCoral
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterAllOcean
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterFreeSeafoam
import net.robertoaiello.spiagge_italia_v2.ui.theme.SunGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeachCard(
    item: BeachWithDistance,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    weatherBadge: String? = null,
    onToggleVisited: (() -> Unit)? = null,
) {
    val beach = item.beach
    val darkTheme = isSystemInDarkTheme()

    ElevatedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BeachThumbnailImage(
                thumbnailAsset = beach.thumbnailAsset,
                hdUrl = beach.effectiveCoverUrl,
                contentDescription = beach.name,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = beach.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "${beach.province} · ${beach.regionName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.distanceKm != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.distance_km, item.distanceKm),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    if (beach.type.isNotBlank()) {
                        val typeAccent = beachTypeAccentColor(beach.typeRawEn)
                        Surface(
                            color = typeAccent.copy(alpha = if (darkTheme) 0.24f else 0.14f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = beach.type,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (darkTheme) Color.White.copy(alpha = 0.92f) else typeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (beach.isUserAdded) {
                        Surface(
                            color = FilterFreeSeafoam.copy(alpha = if (darkTheme) 0.24f else 0.14f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.badge_user_added),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (darkTheme) Color.White.copy(alpha = 0.92f) else FilterFreeSeafoam,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else if (beach.isCatalogCustomized) {
                        Surface(
                            color = FilterAllOcean.copy(alpha = if (darkTheme) 0.24f else 0.14f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.badge_user_edited),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (darkTheme) Color.White.copy(alpha = 0.92f) else FilterAllOcean,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (!weatherBadge.isNullOrBlank()) {
                        Surface(
                            color = FilterAllOcean.copy(alpha = if (darkTheme) 0.28f else 0.14f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = weatherBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (darkTheme) Color.White.copy(alpha = 0.92f) else FilterAllOcean,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (beach.isVisited) {
                        Surface(
                            color = FilterFreeSeafoam.copy(alpha = if (darkTheme) 0.28f else 0.16f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.badge_visited),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (darkTheme) Color.White.copy(alpha = 0.92f) else FilterFreeSeafoam,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (beach.userRating > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = SunGold,
                                )
                                Text(
                                    text = beach.userRating.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = if (beach.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(
                            if (beach.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite,
                        ),
                        tint = if (beach.isFavorite) FavoriteCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onToggleVisited != null) {
                    IconButton(
                        onClick = onToggleVisited,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (beach.isVisited) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = stringResource(R.string.action_mark_visited),
                            tint = if (beach.isVisited) FilterFreeSeafoam else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
