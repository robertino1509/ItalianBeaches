package net.robertoaiello.spiagge_italia_v2.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import java.util.Locale

object ExternalIntents {

    fun openNavigation(context: Context, latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label)
        val navUri = Uri.parse(
            String.format(Locale.US, "google.navigation:q=%.6f,%.6f", latitude, longitude),
        )
        val geoUri = Uri.parse(
            String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)", latitude, longitude, latitude, longitude, encodedLabel),
        )
        if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, navUri))) {
            if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, geoUri))) {
                openOsmWeb(context, latitude, longitude)
            }
        }
    }

    fun openWalkingNavigation(context: Context, latitude: Double, longitude: Double, label: String) {
        val navUri = Uri.parse(
            String.format(Locale.US, "google.navigation:q=%.6f,%.6f&mode=w", latitude, longitude),
        )
        val webUri = Uri.parse(
            String.format(
                Locale.US,
                "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f&travelmode=walking",
                latitude,
                longitude,
            ),
        )
        if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, navUri))) {
            if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, webUri))) {
                openMapLocation(context, latitude, longitude, label)
            }
        }
    }

    fun openMultiStopRouteInMaps(context: Context, beaches: List<Beach>) {
        if (beaches.isEmpty()) return
        if (beaches.size == 1) {
            val b = beaches.first()
            openNavigation(context, b.latitude, b.longitude, b.name)
            return
        }
        val origin = beaches.first()
        val dest = beaches.last()
        val waypoints = beaches.drop(1).dropLast(1).take(9)
        val url = buildString {
            append(
                String.format(
                    Locale.US,
                    "https://www.google.com/maps/dir/?api=1&origin=%.6f,%.6f&destination=%.6f,%.6f&travelmode=driving",
                    origin.latitude,
                    origin.longitude,
                    dest.latitude,
                    dest.longitude,
                ),
            )
            if (waypoints.isNotEmpty()) {
                val wp = waypoints.joinToString("|") {
                    String.format(Locale.US, "%.6f,%.6f", it.latitude, it.longitude)
                }
                append("&waypoints=").append(Uri.encode(wp))
            }
        }
        if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
            Toast.makeText(context, context.getString(R.string.no_maps_app), Toast.LENGTH_SHORT).show()
        }
    }

    fun openMapLocation(context: Context, latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label)
        val geoUri = Uri.parse(
            String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)", latitude, longitude, latitude, longitude, encodedLabel),
        )
        if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, geoUri))) {
            openOsmWeb(context, latitude, longitude)
        }
    }

    fun searchNearbyInMaps(context: Context, latitude: Double, longitude: Double, query: String) {
        val encodedQuery = Uri.encode(query)
        val geoUri = Uri.parse(
            String.format(Locale.US, "geo:%.6f,%.6f?q=%s", latitude, longitude, encodedQuery),
        )
        if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, geoUri))) {
            Toast.makeText(context, context.getString(R.string.no_maps_app), Toast.LENGTH_SHORT).show()
        }
    }

    fun shareBeach(context: Context, beach: Beach) {
        val text = context.getString(
            R.string.share_beach_text,
            beach.name,
            beach.province,
            beach.regionName,
            beach.latitude,
            beach.longitude,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, beach.name)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, context.getString(R.string.action_share))
        tryStartActivity(context, chooser)
    }

    fun shareText(context: Context, subject: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, context.getString(R.string.action_share))
        tryStartActivity(context, chooser)
    }

    fun openUrl(context: Context, url: String) {
        if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
            Toast.makeText(context, context.getString(R.string.no_browser_app), Toast.LENGTH_SHORT).show()
        }
    }

    fun openSupportEmail(
        context: Context,
        email: String,
        appName: String,
        versionName: String,
    ) {
        val subject = Uri.encode("$appName v$versionName")
        val mailUri = Uri.parse("mailto:$email?subject=$subject")
        val intent = Intent(Intent.ACTION_SENDTO, mailUri)
        if (!tryStartActivity(context, intent)) {
            Toast.makeText(context, context.getString(R.string.no_email_app), Toast.LENGTH_SHORT).show()
        }
    }

    fun openReportBeachEmail(
        context: Context,
        email: String,
        appName: String,
        versionName: String,
        beach: Beach,
    ) {
        val subject = Uri.encode(context.getString(R.string.report_email_subject, appName, versionName, beach.name))
        val body = Uri.encode(
            context.getString(
                R.string.report_email_body,
                beach.id,
                beach.name,
                beach.regionName,
                beach.province,
                String.format(Locale.US, "%.5f, %.5f", beach.latitude, beach.longitude),
            ),
        )
        val mailUri = Uri.parse("mailto:$email?subject=$subject&body=$body")
        val intent = Intent(Intent.ACTION_SENDTO, mailUri)
        if (!tryStartActivity(context, intent)) {
            Toast.makeText(context, context.getString(R.string.no_email_app), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openOsmWeb(context: Context, latitude: Double, longitude: Double) {
        val webUri = Uri.parse(
            String.format(Locale.US, "https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=15/%.5f/%.5f", latitude, longitude, latitude, longitude),
        )
        if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, webUri))) {
            Toast.makeText(context, context.getString(R.string.no_maps_app), Toast.LENGTH_SHORT).show()
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean =
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
}
