package net.robertoaiello.spiagge_italia_v2.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachWithDistance
import java.util.Locale

@Composable
internal fun DetailsTab(detail: BeachWithDistance) {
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
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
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
                if (beach.surface.isNotBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    DetailRow(stringResource(R.string.detail_surface), beach.surface)
                }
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
