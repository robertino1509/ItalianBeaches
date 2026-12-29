package net.robertoaiello.spiagge_italia_v2.ui.detail

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.robertoaiello.spiagge_italia_v2.BuildConfig
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachThumbnailImage
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.SeaTopAppBar
import net.robertoaiello.spiagge_italia_v2.ui.theme.FavoriteCoral
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterFreeSeafoam

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeachDetailScreen(
    viewModel: BeachDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onEditBeach: ((Int) -> Unit)? = null,
    onFavoriteAdded: () -> Unit = {},
    onVisitedAdded: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val detail = state.beachWithDistance
    val beach = detail?.beach
    val developerEmail = stringResource(R.string.info_developer_email)
    val appName = stringResource(R.string.app_name)

    Scaffold(
        modifier = modifier,
        topBar = {
            SeaTopAppBar(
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
                        IconButton(
                            onClick = {
                                if (!beach.isVisited) onVisitedAdded()
                                viewModel.toggleVisited()
                            },
                        ) {
                            Icon(
                                imageVector = if (beach.isVisited) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = stringResource(R.string.action_mark_visited),
                                tint = if (beach.isVisited) FilterFreeSeafoam else Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!beach.isFavorite) onFavoriteAdded()
                                viewModel.toggleFavorite()
                            },
                        ) {
                            Icon(
                                imageVector = if (beach.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (beach.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite,
                                ),
                                tint = if (beach.isFavorite) FavoriteCoral else Color.White,
                            )
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.action_more_options),
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_report_beach)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Flag, contentDescription = null)
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        ExternalIntents.openReportBeachEmail(
                                            context = context,
                                            email = developerEmail,
                                            appName = appName,
                                            versionName = BuildConfig.VERSION_NAME,
                                            beach = beach,
                                        )
                                    },
                                )
                                if (onEditBeach != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_edit_beach)) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Edit, contentDescription = null)
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onEditBeach(beach.id)
                                        },
                                    )
                                }
                                if (beach.isUserAdded) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_delete_beach)) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Delete, contentDescription = null)
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            showDeleteConfirm = true
                                        },
                                    )
                                }
                            }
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
            R.string.tab_photos,
            R.string.tab_details,
            R.string.tab_weather,
            R.string.tab_map,
            R.string.tab_nearby,
        )

        val hdHeroUrl = beach.effectiveCoverUrl

        if (showDeleteConfirm && beach.isUserAdded) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text(stringResource(R.string.delete_beach_confirm_title)) },
                text = { Text(stringResource(R.string.delete_beach_confirm_body, beach.name)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirm = false
                            viewModel.deleteUserBeach(onBack)
                        },
                    ) {
                        Text(stringResource(R.string.action_delete_beach))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }

        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        val tabsAndContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Column(modifier = contentModifier) {
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
                        0 -> DescriptionTab(
                            detail = detail,
                            visits = state.visits,
                            trips = state.trips,
                            onRatingSelect = viewModel::setRating,
                            onToggleVisited = {
                                if (!beach.isVisited) onVisitedAdded()
                                viewModel.toggleVisited()
                            },
                            onSetVisitedDate = viewModel::setVisitedDate,
                            onAddVisit = { dateMs, note ->
                                viewModel.addVisit(dateMs, note)
                                Toast.makeText(context, context.getString(R.string.visit_added_toast), Toast.LENGTH_SHORT).show()
                            },
                            onDeleteVisit = viewModel::deleteVisit,
                            onAddToTrip = { tripId ->
                                viewModel.addToTrip(tripId)
                                Toast.makeText(context, context.getString(R.string.trip_stop_added_toast), Toast.LENGTH_SHORT).show()
                            },
                            onCreateTripAndAdd = { title ->
                                viewModel.createTripAndAddBeach(title)
                                Toast.makeText(context, context.getString(R.string.trip_stop_added_toast), Toast.LENGTH_SHORT).show()
                            },
                            onSaveNotes = { notes ->
                                viewModel.saveNotes(notes)
                                Toast.makeText(context, context.getString(R.string.notes_saved), Toast.LENGTH_SHORT).show()
                            },
                        )
                        1 -> PhotosTab(
                            beach = beach,
                            photosState = state.photosState,
                            onRefresh = { viewModel.loadPhotos(forceRefresh = true) },
                            onAddLocalPhoto = viewModel::addLocalPhoto,
                            onRemoveLocalPhoto = viewModel::removeLocalPhoto,
                            onSetAsCover = viewModel::setCustomCover,
                            onRestoreDefaultCover = viewModel::restoreDefaultCover,
                        )
                        2 -> DetailsTab(detail = detail)
                        3 -> WeatherTab(
                            weatherState = state.weatherState,
                            onRetry = { viewModel.loadWeather(forceRefresh = true) },
                        )
                        4 -> MapTab(beach = beach)
                        5 -> NearbyTab(beach = beach)
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                BeachHeroHeader(
                    detail = detail,
                    hdHeroUrl = hdHeroUrl,
                    onNavigate = {
                        ExternalIntents.openNavigation(context, beach.latitude, beach.longitude, beach.name)
                    },
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight(),
                )
                tabsAndContent(
                    Modifier
                        .weight(0.62f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                BeachHeroHeader(
                    detail = detail,
                    hdHeroUrl = hdHeroUrl,
                    onNavigate = {
                        ExternalIntents.openNavigation(context, beach.latitude, beach.longitude, beach.name)
                    },
                )
                tabsAndContent(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BeachHeroHeader(
    detail: BeachWithDistance,
    hdHeroUrl: String?,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(188.dp),
) {
    val beach = detail.beach
    Box(modifier = modifier) {
        BeachThumbnailImage(
            thumbnailAsset = beach.thumbnailAsset,
            hdUrl = hdHeroUrl,
            contentDescription = beach.name,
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
