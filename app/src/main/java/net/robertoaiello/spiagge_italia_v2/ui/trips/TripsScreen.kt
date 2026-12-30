package net.robertoaiello.spiagge_italia_v2.ui.trips

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.Trip
import net.robertoaiello.spiagge_italia_v2.domain.model.TripSummary
import net.robertoaiello.spiagge_italia_v2.ui.components.BeachThumbnailImage
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.SeaTopAppBar
import net.robertoaiello.spiagge_italia_v2.ui.components.UserPhotoStorage
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TripsScreen(
    viewModel: TripsViewModel,
    onTripClick: (Long) -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showCreateDialog by remember { mutableStateOf(false) }
    var showProposeDialog by remember { mutableStateOf(false) }
    var showChecklistDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SeaTopAppBar(
                title = { Text(stringResource(R.string.nav_trips)) },
                actions = {
                    IconButton(onClick = { showChecklistDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Checklist,
                            contentDescription = stringResource(R.string.checklist_action_cd),
                        )
                    }
                    IconButton(onClick = { showProposeDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = stringResource(R.string.trip_propose_action),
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.trip_new_title),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.trips.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Luggage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.empty_trips_title),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_trips_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(onClick = { showProposeDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.trip_propose_action))
                        }
                    }
                }
                isLandscape -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        gridItems(state.trips, key = { it.trip.id }) { summary ->
                            TripCard(
                                summary = summary,
                                onClick = { onTripClick(summary.trip.id) },
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.trips, key = { it.trip.id }) { summary ->
                            TripCard(
                                summary = summary,
                                onClick = { onTripClick(summary.trip.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AddEditTripDialog(
            initialTrip = null,
            onDismiss = { showCreateDialog = false },
            onSave = { title, startMs, endMs, notes, coverPath ->
                showCreateDialog = false
                viewModel.saveTrip(
                    id = null,
                    title = title,
                    startDateEpochMs = startMs,
                    endDateEpochMs = endMs,
                    notes = notes,
                    coverPhotoPath = coverPath,
                    onSaved = onTripClick,
                )
            },
        )
    }

    if (showProposeDialog) {
        ProposeItineraryDialog(
            regions = state.regions,
            isGenerating = state.isGeneratingProposal,
            proposal = state.proposal,
            onGenerate = { regionId, regionLabel, days ->
                viewModel.generateProposal(
                    regionId = regionId,
                    regionLabel = regionLabel,
                    days = days,
                    onEmpty = {
                        Toast.makeText(
                            context,
                            context.getString(R.string.trip_propose_empty),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
            },
            onRemoveStop = viewModel::removeProposedStop,
            onOpenMaps = { stops ->
                ExternalIntents.openMultiStopRouteInMaps(context, stops.map { it.item.beach })
            },
            onSave = { title ->
                showProposeDialog = false
                viewModel.saveProposalAsTrip(
                    title = title,
                    dayLabelBuilder = { day -> context.getString(R.string.trip_propose_day_label, day) },
                    onSaved = onTripClick,
                )
            },
            onDismiss = {
                showProposeDialog = false
                viewModel.dismissProposal()
            },
        )
    }

    if (showChecklistDialog) {
        BeachChecklistDialog(onDismiss = { showChecklistDialog = false })
    }
}

@Composable
private fun TripCard(
    summary: TripSummary,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val trip = summary.trip
    val customCoverFile = trip.coverPhotoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    val dateRange = formatTripDateRange(trip.startDateEpochMs, trip.endDateEpochMs)

    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (customCoverFile != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(customCoverFile)
                        .crossfade(true)
                        .build(),
                    contentDescription = trip.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else if (summary.previewBeach != null) {
                BeachThumbnailImage(
                    thumbnailAsset = summary.previewBeach.thumbnailAsset,
                    hdUrl = summary.previewBeach.effectiveCoverUrl,
                    contentDescription = trip.title,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(84.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Luggage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (dateRange.isNotBlank()) {
                    Text(
                        text = dateRange,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (trip.notes.isNotBlank()) {
                    Text(
                        text = trip.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.trip_stops_count, summary.stopCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddEditTripDialog(
    initialTrip: Trip?,
    onDismiss: () -> Unit,
    onSave: (title: String, startMs: Long, endMs: Long, notes: String, coverPhotoPath: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(initialTrip?.title.orEmpty()) }
    var notes by remember { mutableStateOf(initialTrip?.notes.orEmpty()) }
    var startMs by remember { mutableLongStateOf(initialTrip?.startDateEpochMs ?: 0L) }
    var endMs by remember { mutableLongStateOf(initialTrip?.endDateEpochMs ?: 0L) }
    var coverPath by remember { mutableStateOf(initialTrip?.coverPhotoPath.orEmpty()) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    var pickingStartDate by remember { mutableStateOf<Boolean?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingPhotoFile
        if (success && file != null && file.exists()) {
            coverPath = file.absolutePath
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val copied = UserPhotoStorage.copyFromUri(context, uri, prefix = "trip")
            if (copied != null) coverPath = copied
        }
    }

    val formatter = remember { DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initialTrip == null) R.string.trip_new_title else R.string.trip_edit_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.trip_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { pickingStartDate = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (startMs > 0L) formatter.format(Date(startMs)) else stringResource(R.string.trip_start_date),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = { pickingStartDate = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (endMs > 0L) formatter.format(Date(endMs)) else stringResource(R.string.trip_end_date),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.trip_notes_label)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                val preview = coverPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                if (preview != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(preview).crossfade(true).build(),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = { coverPath = "" },
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.photos_close))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val (file, uri) = UserPhotoStorage.createCameraPhoto(context, prefix = "trip")
                            pendingPhotoFile = file
                            takePictureLauncher.launch(uri)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.add_beach_take_photo))
                    }
                    OutlinedButton(
                        onClick = {
                            pickMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_pick_gallery))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title, startMs, endMs, notes, coverPath) },
            ) {
                Text(stringResource(R.string.action_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    pickingStartDate?.let { isStart ->
        val initial = if (isStart) startMs else endMs
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initial.takeIf { it > 0L } ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { picked ->
                            if (isStart) startMs = picked else endMs = picked
                        }
                        pickingStartDate = null
                    },
                ) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartDate = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

internal fun formatTripDateRange(startMs: Long, endMs: Long): String {
    if (startMs <= 0L && endMs <= 0L) return ""
    val fmt = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
    return when {
        startMs > 0L && endMs > 0L -> "${fmt.format(Date(startMs))} – ${fmt.format(Date(endMs))}"
        startMs > 0L -> fmt.format(Date(startMs))
        else -> fmt.format(Date(endMs))
    }
}

@Composable
private fun ProposeItineraryDialog(
    regions: List<Region>,
    isGenerating: Boolean,
    proposal: TripProposal?,
    onGenerate: (regionId: Int?, regionLabel: String, days: Int) -> Unit,
    onRemoveStop: (Int) -> Unit,
    onOpenMaps: (List<ProposedTripStop>) -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val nearMeLabel = stringResource(R.string.trip_propose_near_me)
    var selectedRegionId by remember { mutableStateOf<Int?>(null) }
    var selectedRegionLabel by remember { mutableStateOf(nearMeLabel) }
    var selectedDays by remember { mutableIntStateOf(3) }
    var tripTitle by remember { mutableStateOf("") }

    val defaultProposalTitle = proposal?.let {
        stringResource(R.string.trip_propose_default_title, it.regionLabel, it.stops.size)
    }.orEmpty()
    LaunchedEffect(proposal?.regionLabel, proposal?.stops?.size) {
        if (proposal != null) {
            tripTitle = defaultProposalTitle
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.trip_propose_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.trip_propose_zone),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedRegionId == null,
                        onClick = {
                            selectedRegionId = null
                            selectedRegionLabel = nearMeLabel
                        },
                        label = { Text(nearMeLabel) },
                    )
                    regions.forEach { region ->
                        FilterChip(
                            selected = selectedRegionId == region.id,
                            onClick = {
                                selectedRegionId = region.id
                                selectedRegionLabel = region.name
                            },
                            label = { Text(region.name) },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.trip_propose_days),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (d in 2..5) {
                        FilterChip(
                            selected = selectedDays == d,
                            onClick = { selectedDays = d },
                            label = { Text("$d") },
                        )
                    }
                }

                Button(
                    enabled = !isGenerating,
                    onClick = { onGenerate(selectedRegionId, selectedRegionLabel, selectedDays) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(stringResource(R.string.trip_propose_generate))
                }

                if (proposal != null && proposal.stops.isNotEmpty()) {
                    OutlinedTextField(
                        value = tripTitle,
                        onValueChange = { tripTitle = it },
                        label = { Text(stringResource(R.string.trip_title_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    proposal.stops.forEach { stop ->
                        val beach = stop.item.beach
                        ElevatedCard(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BeachThumbnailImage(
                                    thumbnailAsset = beach.thumbnailAsset,
                                    hdUrl = beach.effectiveCoverUrl,
                                    contentDescription = beach.name,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${stringResource(R.string.trip_propose_day_label, stop.dayIndex)} · ${beach.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sub = buildString {
                                        append(beach.province)
                                        stop.item.distanceKm?.let {
                                            append(" · ")
                                            append(stringResource(R.string.distance_km, it))
                                        }
                                        stop.weather?.let { w ->
                                            append(" · ${w.temperatureCelsius}°C")
                                        }
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val wave = stop.weather?.marine?.waveHeightMeters
                                    if (wave != null && wave >= 0.5) {
                                        val isRough = wave >= 1.25
                                        val tint = if (isRough) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.WarningAmber,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = stringResource(
                                                    if (isRough) R.string.sea_alert_rough else R.string.sea_alert_moderate,
                                                    wave,
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tint,
                                            )
                                        }
                                    }
                                }
                                if (proposal.stops.size > 2) {
                                    IconButton(
                                        onClick = { onRemoveStop(beach.id) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_delete_beach),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { onOpenMaps(proposal.stops) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.trip_open_maps_route))
                    }
                }
            }
        },
        confirmButton = {
            if (proposal != null && proposal.stops.isNotEmpty()) {
                TextButton(onClick = { onSave(tripTitle) }) {
                    Text(stringResource(R.string.trip_propose_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.photos_close))
            }
        },
    )
}
