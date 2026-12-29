package net.robertoaiello.spiagge_italia_v2.ui.favorites

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.local.UserBackupManager
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachCard
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachSortButton
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.SeaTopAppBar

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    onBeachClick: (Int) -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFavoriteAdded: () -> Unit = {},
    onVisitedAdded: () -> Unit = {},
    pendingTab: FavoritesTab? = null,
    onPendingTabConsumed: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showExportMenu by remember { mutableStateOf(false) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isUserAddedTab = state.selectedTab == FavoritesTab.USER_ADDED

    LaunchedEffect(pendingTab) {
        if (pendingTab != null) {
            viewModel.selectTab(pendingTab)
            onPendingTabConsumed()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val (json, count) = if (isUserAddedTab) {
                    viewModel.exportCustomBeachesJson()
                } else {
                    viewModel.exportBackupJson()
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
                count
            }.onSuccess { count ->
                val msgRes = if (isUserAddedTab) {
                    R.string.custom_backup_export_success
                } else {
                    R.string.backup_export_success
                }
                Toast.makeText(
                    context,
                    context.getString(msgRes, count),
                    Toast.LENGTH_SHORT,
                ).show()
            }.onFailure {
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                if (isUserAddedTab) {
                    val raw = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Cannot open input stream")
                    }
                    val count = viewModel.importCustomBeachesJson(raw)
                    count to 0
                } else {
                    val stats = withContext(Dispatchers.IO) {
                        val photosDir = File(context.filesDir, "user_photos")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            viewModel.importAutoBackup(input, photosDir)
                        } ?: error("Cannot open input stream")
                    }
                    stats.beachesCount to stats.photosCount
                }
            }.onSuccess { (count, photosCount) ->
                val message = when {
                    isUserAddedTab -> context.getString(R.string.custom_backup_import_success, count)
                    photosCount > 0 -> context.getString(R.string.backup_import_full_success, count, photosCount)
                    else -> context.getString(R.string.backup_import_success, count)
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val fullZipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        viewModel.exportFullBackupZip(out)
                    } ?: error("Cannot open output stream")
                }
            }.onSuccess { stats ->
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_export_full_success, stats.beachesCount, stats.photosCount),
                    Toast.LENGTH_SHORT,
                ).show()
            }.onFailure {
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SeaTopAppBar(
                title = { Text(stringResource(R.string.nav_favorites)) },
                actions = {
                    Box {
                        IconButton(
                            onClick = {
                                if (isUserAddedTab) {
                                    exportLauncher.launch(
                                        UserBackupManager.datedBackupFileName("spiagge_italia_custom_places", "json"),
                                    )
                                } else {
                                    showExportMenu = true
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Upload,
                                contentDescription = stringResource(R.string.action_export_backup),
                            )
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_export_backup_lite)) },
                                onClick = {
                                    showExportMenu = false
                                    exportLauncher.launch(
                                        UserBackupManager.datedBackupFileName("spiagge_italia_backup", "json"),
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_export_backup_full)) },
                                onClick = {
                                    showExportMenu = false
                                    fullZipExportLauncher.launch(
                                        UserBackupManager.datedBackupFileName("spiagge_italia_full_backup", "zip"),
                                    )
                                },
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val mimeTypes = if (isUserAddedTab) {
                                arrayOf("application/json")
                            } else {
                                arrayOf(
                                    "application/json",
                                    "application/zip",
                                    "application/x-zip-compressed",
                                )
                            }
                            importLauncher.launch(mimeTypes)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = stringResource(R.string.action_import_backup_auto),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                SegmentedButton(
                    selected = state.selectedTab == FavoritesTab.SAVED,
                    onClick = { viewModel.selectTab(FavoritesTab.SAVED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    icon = {},
                ) {
                    Text(
                        text = stringResource(R.string.favorites_tab_saved, state.favoritesCount),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SegmentedButton(
                    selected = state.selectedTab == FavoritesTab.VISITED,
                    onClick = { viewModel.selectTab(FavoritesTab.VISITED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    icon = {},
                ) {
                    Text(
                        text = stringResource(R.string.favorites_tab_visited, state.visitedCount),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SegmentedButton(
                    selected = state.selectedTab == FavoritesTab.USER_ADDED,
                    onClick = { viewModel.selectTab(FavoritesTab.USER_ADDED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    icon = {},
                ) {
                    Text(
                        text = stringResource(R.string.favorites_tab_user_added, state.userAddedCount),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                state.beaches.isEmpty() -> {
                    val emptyIcon = when (state.selectedTab) {
                        FavoritesTab.SAVED -> Icons.Outlined.FavoriteBorder
                        FavoritesTab.VISITED -> Icons.Outlined.CheckCircle
                        FavoritesTab.USER_ADDED -> Icons.Outlined.AddLocationAlt
                    }
                    val emptyTitleRes = when (state.selectedTab) {
                        FavoritesTab.SAVED -> R.string.empty_favorites_title
                        FavoritesTab.VISITED -> R.string.empty_visited_title
                        FavoritesTab.USER_ADDED -> R.string.empty_user_added_title
                    }
                    val emptyBodyRes = when (state.selectedTab) {
                        FavoritesTab.SAVED -> R.string.empty_favorites_body
                        FavoritesTab.VISITED -> R.string.empty_visited_body
                        FavoritesTab.USER_ADDED -> R.string.empty_user_added_body
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = emptyIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(emptyTitleRes),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(emptyBodyRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                else -> {
                    val groupedByRegion = remember(state.beaches, state.groupByRegion) {
                        if (state.groupByRegion) {
                            state.beaches.groupBy { it.beach.regionName }.toSortedMap()
                        } else {
                            emptyMap()
                        }
                    }
                    val undatedLabel = stringResource(R.string.diary_year_undated)
                    val groupedByYear = remember(state.beaches, state.groupVisitedByYear, state.selectedTab, undatedLabel) {
                        if (state.selectedTab == FavoritesTab.VISITED && state.groupVisitedByYear) {
                            val cal = Calendar.getInstance()
                            state.beaches
                                .groupBy { item ->
                                    val ts = item.beach.visitedAtEpochMs
                                    if (ts > 0L) {
                                        cal.timeInMillis = ts
                                        cal.get(Calendar.YEAR).toString()
                                    } else {
                                        undatedLabel
                                    }
                                }
                                .toSortedMap(
                                    compareBy<String> { it == undatedLabel }
                                        .thenByDescending { it },
                                )
                        } else {
                            emptyMap()
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                    FavoritesControlsBar(
                        beachesCount = state.beaches.size,
                        showYearFilter = state.selectedTab == FavoritesTab.VISITED,
                        showPersonalFilters = state.selectedTab == FavoritesTab.USER_ADDED,
                        personalSubFilter = state.personalSubFilter,
                        groupVisitedByYear = state.groupVisitedByYear,
                        groupByRegion = state.groupByRegion,
                        sortMode = state.sortMode,
                        onTogglePersonalSubFilter = viewModel::togglePersonalSubFilter,
                        onToggleGroupByYear = viewModel::toggleGroupByYear,
                        onToggleGroupByRegion = viewModel::toggleGroupByRegion,
                        onSortSelected = viewModel::onSortChange,
                    )
                    val showDiaryCard = state.selectedTab == FavoritesTab.VISITED && state.visitedCount > 0
                    val onToggleHeart: (Int, Boolean) -> Unit = { beachId, wasFavorite ->
                        if (!wasFavorite && state.selectedTab != FavoritesTab.SAVED) {
                            onFavoriteAdded()
                        }
                        viewModel.toggleFavorite(beachId, wasFavorite)
                    }
                    val onToggleVisitedItem: (Int, Boolean) -> Unit = { beachId, wasVisited ->
                        if (!wasVisited) {
                            onVisitedAdded()
                        }
                        viewModel.toggleVisited(beachId, wasVisited)
                    }
                    val activeGroups = when {
                        state.selectedTab == FavoritesTab.VISITED && state.groupVisitedByYear -> groupedByYear
                        state.groupByRegion -> groupedByRegion
                        else -> emptyMap()
                    }
                    if (isLandscape) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (showDiaryCard) {
                                item(
                                    key = "visited_diary_stats",
                                    span = { GridItemSpan(2) },
                                ) {
                                    VisitedDiaryStatsCard(
                                        visitedCount = state.visitedCount,
                                        totalBeachCount = state.totalBeachCount,
                                        exploredSeasCount = state.exploredSeasCount,
                                        regionStats = state.visitedRegionStats,
                                        selectedRegion = state.selectedVisitedRegion,
                                        onSelectRegion = viewModel::toggleVisitedRegion,
                                    )
                                }
                            }
                            if (activeGroups.isNotEmpty()) {
                                activeGroups.forEach { (groupName, groupBeaches) ->
                                    item(
                                        key = "group_$groupName",
                                        span = { GridItemSpan(2) },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = groupName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = groupBeaches.size.toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    gridItems(groupBeaches, key = { it.beach.id }) { item ->
                                        BeachCard(
                                            item = item,
                                            onClick = { onBeachClick(item.beach.id) },
                                            onToggleFavorite = {
                                                onToggleHeart(item.beach.id, item.beach.isFavorite)
                                            },
                                            onToggleVisited = {
                                                onToggleVisitedItem(item.beach.id, item.beach.isVisited)
                                            },
                                        )
                                    }
                                }
                            } else {
                                gridItems(state.beaches, key = { it.beach.id }) { item ->
                                    BeachCard(
                                        item = item,
                                        onClick = { onBeachClick(item.beach.id) },
                                        onToggleFavorite = {
                                            onToggleHeart(item.beach.id, item.beach.isFavorite)
                                        },
                                        onToggleVisited = {
                                            onToggleVisitedItem(item.beach.id, item.beach.isVisited)
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (showDiaryCard) {
                            item(key = "visited_diary_stats") {
                                VisitedDiaryStatsCard(
                                    visitedCount = state.visitedCount,
                                    totalBeachCount = state.totalBeachCount,
                                    exploredSeasCount = state.exploredSeasCount,
                                    regionStats = state.visitedRegionStats,
                                    selectedRegion = state.selectedVisitedRegion,
                                    onSelectRegion = viewModel::toggleVisitedRegion,
                                )
                            }
                        }
                        if (activeGroups.isNotEmpty()) {
                            activeGroups.forEach { (groupName, groupBeaches) ->
                                item(key = "group_$groupName") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = groupName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = groupBeaches.size.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                items(groupBeaches, key = { it.beach.id }) { item ->
                                    BeachCard(
                                        item = item,
                                        onClick = { onBeachClick(item.beach.id) },
                                        onToggleFavorite = {
                                            onToggleHeart(item.beach.id, item.beach.isFavorite)
                                        },
                                        onToggleVisited = {
                                            onToggleVisitedItem(item.beach.id, item.beach.isVisited)
                                        },
                                    )
                                }
                            }
                        } else {
                            items(state.beaches, key = { it.beach.id }) { item ->
                                BeachCard(
                                    item = item,
                                    onClick = { onBeachClick(item.beach.id) },
                                    onToggleFavorite = {
                                        onToggleHeart(item.beach.id, item.beach.isFavorite)
                                    },
                                    onToggleVisited = {
                                        onToggleVisitedItem(item.beach.id, item.beach.isVisited)
                                    },
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun VisitedDiaryStatsCard(
    visitedCount: Int,
    totalBeachCount: Int,
    exploredSeasCount: Int,
    regionStats: List<VisitedRegionStat>,
    selectedRegion: String?,
    onSelectRegion: (String?) -> Unit,
) {
    val context = LocalContext.current
    val safeTotal = totalBeachCount.coerceAtLeast(1)
    val progress = (visitedCount.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val percentText = String.format(Locale.US, "%.1f%%", progress * 100f)
    val selectedStat = selectedRegion?.let { sel -> regionStats.firstOrNull { it.regionName == sel } }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.diary_stats_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            val topRegion = regionStats.firstOrNull()
                            val topLabel = if (topRegion != null) {
                                "${topRegion.regionName} (${topRegion.visitedCount}/${topRegion.totalCount})"
                            } else {
                                "—"
                            }
                            val subject = context.getString(R.string.diary_share_subject)
                            val body = context.getString(
                                R.string.diary_share_text,
                                visitedCount,
                                totalBeachCount,
                                regionStats.size,
                                exploredSeasCount,
                                topLabel,
                            )
                            ExternalIntents.shareText(context, subject, body)
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.diary_share_action),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = stringResource(
                    R.string.diary_stats_summary_seas,
                    visitedCount,
                    totalBeachCount,
                    regionStats.size,
                    exploredSeasCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )

            if (selectedStat != null && selectedStat.totalCount > 0) {
                val regProgress = (selectedStat.visitedCount.toFloat() / selectedStat.totalCount.toFloat()).coerceIn(0f, 1f)
                val regPct = String.format(Locale.US, "%.1f%%", regProgress * 100f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = selectedStat.regionName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${selectedStat.visitedCount} / ${selectedStat.totalCount} · $regPct",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { regProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            if (regionStats.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (selectedRegion != null) {
                        item(key = "all_regions") {
                            FilterChip(
                                selected = false,
                                onClick = { onSelectRegion(null) },
                                label = { Text(stringResource(R.string.diary_stats_all_regions)) },
                            )
                        }
                    }
                    items(regionStats, key = { it.regionName }) { stat ->
                        val isSelected = selectedRegion == stat.regionName
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectRegion(stat.regionName) },
                            label = { Text("${stat.regionName} (${stat.visitedCount}/${stat.totalCount})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesControlsBar(
    beachesCount: Int,
    showYearFilter: Boolean,
    showPersonalFilters: Boolean,
    personalSubFilter: PersonalSubFilter,
    groupVisitedByYear: Boolean,
    groupByRegion: Boolean,
    sortMode: net.robertoaiello.spiagge_italia_v2.domain.model.BeachSortMode,
    onTogglePersonalSubFilter: (PersonalSubFilter) -> Unit,
    onToggleGroupByYear: () -> Unit,
    onToggleGroupByRegion: () -> Unit,
    onSortSelected: (net.robertoaiello.spiagge_italia_v2.domain.model.BeachSortMode) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.beaches_count, beachesCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            BeachSortButton(
                sortMode = sortMode,
                onSortSelected = onSortSelected,
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "group_by_region") {
                FilterChip(
                    selected = groupByRegion,
                    onClick = onToggleGroupByRegion,
                    label = {
                        Text(
                            text = stringResource(R.string.favorites_group_by_region),
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
            if (showPersonalFilters) {
                item(key = "personal_added") {
                    FilterChip(
                        selected = personalSubFilter == PersonalSubFilter.ADDED,
                        onClick = { onTogglePersonalSubFilter(PersonalSubFilter.ADDED) },
                        label = {
                            Text(
                                text = stringResource(R.string.filter_personal_added),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
                item(key = "personal_edited") {
                    FilterChip(
                        selected = personalSubFilter == PersonalSubFilter.EDITED,
                        onClick = { onTogglePersonalSubFilter(PersonalSubFilter.EDITED) },
                        label = {
                            Text(
                                text = stringResource(R.string.filter_personal_edited),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            if (showYearFilter) {
                item(key = "group_by_year") {
                    FilterChip(
                        selected = groupVisitedByYear,
                        onClick = onToggleGroupByYear,
                        label = {
                            Text(
                                text = stringResource(R.string.favorites_group_by_year),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }
    }
}
