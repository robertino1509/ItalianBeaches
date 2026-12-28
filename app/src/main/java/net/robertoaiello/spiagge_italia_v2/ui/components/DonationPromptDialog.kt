package net.robertoaiello.spiagge_italia_v2.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R

@Composable
fun DonationPromptDialog(
    onDonatePayPal: () -> Unit,
    onDonateGoFundMe: () -> Unit,
    onLater: () -> Unit,
    onDismissForever: () -> Unit,
) {
    val context = LocalContext.current
    val paypalUrl = stringResource(R.string.info_paypal_url)
    val gofundmeUrl = stringResource(R.string.info_gofundme_url)

    AlertDialog(
        onDismissRequest = onLater,
        icon = {
            Icon(
                imageVector = Icons.Outlined.VolunteerActivism,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(text = stringResource(R.string.donation_dialog_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.donation_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = {
                        onDonatePayPal()
                        ExternalIntents.openUrl(context, paypalUrl)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.info_paypal_action))
                }
                FilledTonalButton(
                    onClick = {
                        onDonateGoFundMe()
                        ExternalIntents.openUrl(context, gofundmeUrl)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VolunteerActivism,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.info_gofundme_action))
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismissForever) {
                    Text(stringResource(R.string.donation_dialog_never))
                }
                TextButton(onClick = onLater) {
                    Text(stringResource(R.string.donation_dialog_later))
                }
            }
        },
    )
}
