package net.robertoaiello.spiagge_italia_v2.ui.trips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.local.BeachChecklistStorage
import net.robertoaiello.spiagge_italia_v2.data.local.ChecklistItem
import java.util.UUID

@Composable
fun BeachChecklistDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val storage = remember { BeachChecklistStorage(context) }
    val defaultLabels = listOf(
        stringResource(R.string.checklist_default_sunscreen),
        stringResource(R.string.checklist_default_water),
        stringResource(R.string.checklist_default_towel),
        stringResource(R.string.checklist_default_umbrella),
        stringResource(R.string.checklist_default_sunglasses),
        stringResource(R.string.checklist_default_flipflops),
        stringResource(R.string.checklist_default_snorkel),
        stringResource(R.string.checklist_default_docs),
    )
    var items by remember { mutableStateOf(storage.load(defaultLabels)) }
    var newItemText by remember { mutableStateOf("") }

    fun updateItems(next: List<ChecklistItem>) {
        items = next
        storage.save(next)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Checklist,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(stringResource(R.string.checklist_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val checkedCount = items.count { it.checked }
                Text(
                    text = stringResource(R.string.checklist_progress, checkedCount, items.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    updateItems(
                                        items.map {
                                            if (it.id == item.id) it.copy(checked = !it.checked) else it
                                        },
                                    )
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.checked,
                                onCheckedChange = { checked ->
                                    updateItems(
                                        items.map {
                                            if (it.id == item.id) it.copy(checked = checked) else it
                                        },
                                    )
                                },
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                                color = if (item.checked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { updateItems(items.filterNot { it.id == item.id }) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = newItemText,
                        onValueChange = { newItemText = it },
                        placeholder = { Text(stringResource(R.string.checklist_add_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        enabled = newItemText.isNotBlank(),
                        onClick = {
                            val label = newItemText.trim()
                            if (label.isNotEmpty()) {
                                updateItems(
                                    items + ChecklistItem(
                                        id = UUID.randomUUID().toString(),
                                        label = label,
                                        checked = false,
                                    ),
                                )
                                newItemText = ""
                            }
                        },
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.photos_close))
            }
        },
        dismissButton = {
            TextButton(
                enabled = items.any { it.checked },
                onClick = { updateItems(items.map { it.copy(checked = false) }) },
            ) {
                Text(stringResource(R.string.checklist_reset))
            }
        },
    )
}
