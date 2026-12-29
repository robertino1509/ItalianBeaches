package net.robertoaiello.spiagge_italia_v2.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachVisit
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import net.robertoaiello.spiagge_italia_v2.domain.model.ItalianSeaMapper
import net.robertoaiello.spiagge_italia_v2.domain.model.TripSummary
import net.robertoaiello.spiagge_italia_v2.ui.components.ExternalIntents
import net.robertoaiello.spiagge_italia_v2.ui.components.beachTypeAccentColor
import net.robertoaiello.spiagge_italia_v2.ui.components.serviceBadgeAccentColor
import net.robertoaiello.spiagge_italia_v2.ui.theme.FilterFreeSeafoam
import net.robertoaiello.spiagge_italia_v2.ui.theme.SunGold
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun DescriptionTab(
    detail: BeachWithDistance,
    visits: List<BeachVisit>,
    trips: List<TripSummary>,
    onRatingSelect: (Int) -> Unit,
    onToggleVisited: () -> Unit,
    onSetVisitedDate: (Long) -> Unit,
    onAddVisit: (Long, String) -> Unit,
    onDeleteVisit: (Long) -> Unit,
    onAddToTrip: (Long) -> Unit,
    onCreateTripAndAdd: (String) -> Unit,
    onSaveNotes: (String) -> Unit,
) {
    val beach = detail.beach
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    var notesDraft by rememberSaveable(beach.id, beach.userNotes) { mutableStateOf(beach.userNotes) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddVisitDialog by remember { mutableStateOf(false) }
    var showAddToTripDialog by remember { mutableStateOf(false) }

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
                val typeAccent = beachTypeAccentColor(beach.typeRawEn)
                AssistChip(
                    onClick = {},
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.BeachAccess,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (darkTheme) Color.White.copy(alpha = 0.92f) else typeAccent,
                        )
                    },
                    label = { Text(beach.type) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = typeAccent.copy(alpha = if (darkTheme) 0.24f else 0.14f),
                        labelColor = if (darkTheme) Color.White.copy(alpha = 0.92f) else typeAccent,
                    ),
                    border = BorderStroke(1.dp, typeAccent.copy(alpha = if (darkTheme) 0.50f else 0.40f)),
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
            if (beach.surface.isNotBlank()) {
                AssistChip(
                    onClick = {},
                    label = { Text(beach.surface) },
                )
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        ) {
            Text(
                text = beach.description.ifBlank { stringResource(R.string.detail_not_available) },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        }

        val seaName = stringResource(ItalianSeaMapper.seaNameRes(beach))
        val mgmtTipRes = when {
            beach.managementRawEn.contains("Serviced", ignoreCase = true) &&
                beach.managementRawEn.contains("Free", ignoreCase = true) -> R.string.tip_management_both
            beach.managementRawEn.contains("Serviced", ignoreCase = true) -> R.string.tip_management_serviced
            else -> R.string.tip_management_free
        }
        val crowdTipRes = when {
            beach.crowding.equals("Alta", ignoreCase = true) -> R.string.tip_crowding_high
            beach.crowding.equals("Bassa", ignoreCase = true) -> R.string.tip_crowding_low
            else -> R.string.tip_crowding_medium
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.section_practical_info),
                    style = MaterialTheme.typography.titleMedium,
                )
                PracticalInfoRow(
                    icon = Icons.Outlined.WaterDrop,
                    text = "${stringResource(R.string.info_sea_label)}: $seaName",
                )
                if (beach.surface.isNotBlank()) {
                    PracticalInfoRow(
                        icon = Icons.Outlined.BeachAccess,
                        text = "${stringResource(R.string.detail_surface)}: ${beach.surface}",
                    )
                }
                PracticalInfoRow(
                    icon = Icons.Outlined.BeachAccess,
                    text = stringResource(mgmtTipRes),
                )
                PracticalInfoRow(
                    icon = Icons.Outlined.Groups,
                    text = stringResource(crowdTipRes),
                )
            }
        }

        if (beach.wikiSummary.isNotBlank()) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.section_wikipedia),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = beach.wikiSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (beach.wikiUrl.isNotBlank()) {
                        TextButton(
                            onClick = { ExternalIntents.openUrl(context, beach.wikiUrl) },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_read_wikipedia))
                        }
                    }
                }
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.section_my_diary),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (star in 1..5) {
                            val filled = star <= beach.userRating
                            IconButton(
                                onClick = { onRatingSelect(star) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = stringResource(R.string.rating_cd, star),
                                    tint = if (filled) SunGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                    FilterChip(
                        selected = beach.isVisited,
                        onClick = onToggleVisited,
                        label = { Text(stringResource(R.string.action_mark_visited)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (beach.isVisited) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FilterFreeSeafoam,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                        ),
                    )
                }
                if (beach.isVisited) {
                    val dateLabel = if (beach.visitedAtEpochMs > 0L) {
                        val formatted = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                            .format(Date(beach.visitedAtEpochMs))
                        stringResource(R.string.diary_visited_on, formatted)
                    } else {
                        stringResource(R.string.diary_date_unset)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { showDatePicker = true }) {
                                Text(stringResource(R.string.diary_change_date))
                            }
                            if (beach.visitedAtEpochMs > 0L) {
                                IconButton(
                                    onClick = { onSetVisitedDate(0L) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.diary_clear_date),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showAddVisitDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_add_visit))
                    }
                    OutlinedButton(
                        onClick = { showAddToTripDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Luggage, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_add_to_trip))
                    }
                }
                if (visits.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.section_visit_history, visits.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    visits.forEach { visit ->
                        val formatted = if (visit.visitedAtEpochMs > 0L) {
                            DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                                .format(Date(visit.visitedAtEpochMs))
                        } else {
                            stringResource(R.string.diary_date_unset)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatted,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                if (visit.note.isNotBlank()) {
                                    Text(
                                        text = visit.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteVisit(visit.id) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete_beach),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    placeholder = { Text(stringResource(R.string.notes_placeholder)) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    FilledTonalButton(onClick = { onSaveNotes(notesDraft) }) {
                        Text(stringResource(R.string.action_save_notes))
                    }
                }
            }
        }

        val serviceList = remember(beach.services) {
            beach.services.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
        if (serviceList.isNotEmpty()) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.section_onsite_services),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        serviceList.forEach { service ->
                            val serviceAccent = serviceBadgeAccentColor(service)
                            AssistChip(
                                onClick = {},
                                label = { Text(service) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = serviceAccent.copy(alpha = if (darkTheme) 0.24f else 0.14f),
                                    labelColor = if (darkTheme) Color.White.copy(alpha = 0.92f) else serviceAccent,
                                ),
                                border = BorderStroke(1.dp, serviceAccent.copy(alpha = if (darkTheme) 0.50f else 0.40f)),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = beach.visitedAtEpochMs.takeIf { it > 0L }
                ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { onSetVisitedDate(it) }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showAddVisitDialog) {
        var visitDateMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
        var visitNote by remember { mutableStateOf("") }
        var showVisitDatePicker by remember { mutableStateOf(false) }
        val formattedVisitDate = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
            .format(Date(visitDateMs))

        AlertDialog(
            onDismissRequest = { showAddVisitDialog = false },
            title = { Text(stringResource(R.string.action_add_visit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showVisitDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(formattedVisitDate)
                    }
                    OutlinedTextField(
                        value = visitNote,
                        onValueChange = { visitNote = it },
                        label = { Text(stringResource(R.string.visit_note_hint)) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddVisit(visitDateMs, visitNote)
                        showAddVisitDialog = false
                    },
                ) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddVisitDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )

        if (showVisitDatePicker) {
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = visitDateMs)
            DatePickerDialog(
                onDismissRequest = { showVisitDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { visitDateMs = it }
                            showVisitDatePicker = false
                        },
                    ) {
                        Text(stringResource(R.string.action_done))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showVisitDatePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) {
                DatePicker(state = pickerState)
            }
        }
    }

    if (showAddToTripDialog) {
        var newTripTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddToTripDialog = false },
            title = { Text(stringResource(R.string.action_add_to_trip)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (trips.isNotEmpty()) {
                        trips.forEach { summary ->
                            OutlinedButton(
                                onClick = {
                                    onAddToTrip(summary.trip.id)
                                    showAddToTripDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${summary.trip.title} (${summary.stopCount})",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                    OutlinedTextField(
                        value = newTripTitle,
                        onValueChange = { newTripTitle = it },
                        label = { Text(stringResource(R.string.trip_new_title_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newTripTitle.isNotBlank(),
                    onClick = {
                        onCreateTripAndAdd(newTripTitle)
                        showAddToTripDialog = false
                    },
                ) {
                    Text(stringResource(R.string.trip_create_and_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddToTripDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun PracticalInfoRow(
    icon: ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun localizedCrowding(raw: String): String =
    when {
        raw.equals("Alta", ignoreCase = true) -> stringResource(R.string.crowding_high)
        raw.equals("Media", ignoreCase = true) -> stringResource(R.string.crowding_medium)
        raw.equals("Bassa", ignoreCase = true) -> stringResource(R.string.crowding_low)
        else -> raw.ifBlank { stringResource(R.string.detail_not_available) }
    }
