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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.local.UserBackupManager
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachCard
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachSortButton
import net.robertoaiello.spiagge_italia_v2.ui.components.SeaTopAppBar

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    onBeachClick: (Int) -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showExportMenu by remember { mutableStateOf(false) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val (json, count) = if (state.showUserAddedTab) {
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
                val msgRes = if (state.showUserAddedTab) {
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
                if (state.showUserAddedTab) {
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
                    state.showUserAddedTab -> context.getString(R.string.custom_backup_import_success, count)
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
        topBar = {
            SeaTopAppBar(
                title = { Text(stringResource(R.string.nav_favorites)) },
                actions = {
                    Box {
                        IconButton(
                            onClick = {
                                if (state.showUserAddedTab) {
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
                            val mimeTypes = if (state.showUserAddedTab) {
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
                    selected = !state.showUserAddedTab,
                    onClick = { viewModel.selectTab(userAdded = false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text(stringResource(R.string.favorites_tab_saved, state.favoritesCount))
                }
                SegmentedButton(
                    selected = state.showUserAddedTab,
                    onClick = { viewModel.selectTab(userAdded = true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text(stringResource(R.string.favorites_tab_user_added, state.userAddedCount))
                }
            }

            if (state.visitedCount > 0 && state.totalBeachCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.favorites_visited_counter,
                            state.visitedCount,
                            state.totalBeachCount,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (state.showUserAddedTab) {
                                Icons.Outlined.AddLocationAlt
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(
                                if (state.showUserAddedTab) {
                                    R.string.empty_user_added_title
                                } else {
                                    R.string.empty_favorites_title
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(
                                if (state.showUserAddedTab) {
                                    R.string.empty_user_added_body
                                } else {
                                    R.string.empty_favorites_body
                                },
                            ),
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

                    Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.beaches_count, state.beaches.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = state.groupByRegion,
                                onClick = viewModel::toggleGroupByRegion,
                                label = { Text(stringResource(R.string.favorites_group_by_region)) },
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
                            BeachSortButton(
                                sortMode = state.sortMode,
                                onSortSelected = viewModel::onSortChange,
                            )
                        }
                    }
                    if (isLandscape) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (state.groupByRegion) {
                                groupedByRegion.forEach { (regionName, regionBeaches) ->
                                    item(
                                        key = "region_$regionName",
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
                                                text = regionName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = regionBeaches.size.toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    gridItems(regionBeaches, key = { it.beach.id }) { item ->
                                        BeachCard(
                                            item = item,
                                            onClick = { onBeachClick(item.beach.id) },
                                            onToggleFavorite = {
                                                viewModel.toggleFavorite(item.beach.id, item.beach.isFavorite)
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
                                            viewModel.toggleFavorite(item.beach.id, item.beach.isFavorite)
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
                        if (state.groupByRegion) {
                            groupedByRegion.forEach { (regionName, regionBeaches) ->
                                item(key = "region_$regionName") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = regionName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = regionBeaches.size.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                items(regionBeaches, key = { it.beach.id }) { item ->
                                    BeachCard(
                                        item = item,
                                        onClick = { onBeachClick(item.beach.id) },
                                        onToggleFavorite = {
                                            viewModel.toggleFavorite(item.beach.id, item.beach.isFavorite)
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
                                        viewModel.toggleFavorite(item.beach.id, item.beach.isFavorite)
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
