package net.robertoaiello.spiagge_italia_v2.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.local.ParkingSpot
import net.robertoaiello.spiagge_italia_v2.data.local.ParkingSpotStorage
import net.robertoaiello.spiagge_italia_v2.data.location.DistanceCalculator
import net.robertoaiello.spiagge_italia_v2.data.location.UserLocation
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ParkingSpotDialog(
    onDismiss: () -> Unit,
    onChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val storage = remember { ParkingSpotStorage(context) }
    var savedSpot by remember { mutableStateOf(storage.load()) }
    var note by remember(savedSpot) { mutableStateOf(savedSpot?.note.orEmpty()) }
    val currentLoc = remember { readLastKnownLocation(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.DirectionsCar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(stringResource(R.string.parking_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val spot = savedSpot
                if (spot != null) {
                    ElevatedCard(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val timeStr = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                                .format(Date(spot.savedAtEpochMs))
                            Text(
                                text = stringResource(R.string.parking_saved_at, timeStr),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = String.format(Locale.US, "%.5f, %.5f", spot.latitude, spot.longitude),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (currentLoc != null) {
                                val distKm = DistanceCalculator.distanceKm(
                                    currentLoc.latitude,
                                    currentLoc.longitude,
                                    spot.latitude,
                                    spot.longitude,
                                )
                                Text(
                                    text = stringResource(R.string.distance_km, distKm),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (spot.note.isNotBlank()) {
                                Text(
                                    text = spot.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            ExternalIntents.openWalkingNavigation(
                                context = context,
                                latitude = spot.latitude,
                                longitude = spot.longitude,
                                label = context.getString(R.string.parking_title),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.DirectionsWalk, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.parking_walk_back))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.parking_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.parking_note_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedButton(
                    onClick = {
                        val loc = readLastKnownLocation(context)
                        if (loc == null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.add_beach_gps_unavailable),
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            val next = ParkingSpot(
                                latitude = loc.latitude,
                                longitude = loc.longitude,
                                savedAtEpochMs = System.currentTimeMillis(),
                                note = note,
                            )
                            storage.save(next)
                            savedSpot = next
                            onChanged(true)
                            Toast.makeText(
                                context,
                                context.getString(R.string.parking_saved_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (savedSpot == null) R.string.parking_save_now else R.string.parking_update_now,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.photos_close))
            }
        },
        dismissButton = {
            if (savedSpot != null) {
                TextButton(
                    onClick = {
                        storage.clear()
                        savedSpot = null
                        note = ""
                        onChanged(false)
                        Toast.makeText(
                            context,
                            context.getString(R.string.parking_cleared_toast),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.parking_clear))
                }
            }
        },
    )
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): UserLocation? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
    )
    val best = providers.mapNotNull { p ->
        runCatching { lm.getLastKnownLocation(p) }.getOrNull()
    }.maxByOrNull { it.time } ?: return null
    return UserLocation(best.latitude, best.longitude)
}
