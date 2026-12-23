package net.robertoaiello.spiagge_italia_v2.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class PlaceSuggestion(
    val suggestedName: String?,
    val regionName: String?,
    val province: String?,
    val description: String?,
) {
    fun hasAnyData(): Boolean =
        !suggestedName.isNullOrBlank() ||
            !regionName.isNullOrBlank() ||
            !province.isNullOrBlank() ||
            !description.isNullOrBlank()
}

class PlaceLookupClient(
    private val httpClient: OkHttpClient = defaultOkHttpClient(),
) {
    suspend fun lookupPlace(
        latitude: Double,
        longitude: Double,
        locale: Locale = Locale.getDefault(),
    ): Result<PlaceSuggestion> = withContext(Dispatchers.IO) {
        runCatching {
            val lang = if (locale.language.equals("it", ignoreCase = true)) "it" else "en"
            val nominatim = fetchNominatim(latitude, longitude, lang)
            val wikiExtract = fetchWikipediaSummaryBestEffort(latitude, longitude, lang)
            PlaceSuggestion(
                suggestedName = nominatim.name,
                regionName = nominatim.state,
                province = nominatim.provinceOrTown,
                description = wikiExtract,
            )
        }
    }

    private data class NominatimInfo(
        val name: String?,
        val state: String?,
        val provinceOrTown: String?,
    )

    private fun fetchNominatim(
        latitude: Double,
        longitude: Double,
        lang: String,
    ): NominatimInfo {
        val url = NOMINATIM_URL.toHttpUrl().newBuilder()
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("lat", String.format(Locale.US, "%.5f", latitude))
            .addQueryParameter("lon", String.format(Locale.US, "%.5f", longitude))
            .addQueryParameter("zoom", "14")
            .addQueryParameter("addressdetails", "1")
            .addQueryParameter("accept-language", lang)
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Nominatim HTTP ${response.code}")
            }
            val body = response.body?.string() ?: return NominatimInfo(null, null, null)
            val root = JSONObject(body)
            val address = root.optJSONObject("address")
            val name = root.optString("name").trim().takeIf { it.isNotEmpty() }
            val isoCode = address?.optString("ISO3166-2-lvl4")?.trim()?.uppercase(Locale.ROOT)
            val state = address?.optString("state")?.trim()?.takeIf { it.isNotEmpty() }
                ?: address?.optString("region")?.trim()?.takeIf { it.isNotEmpty() }
                ?: isoCode?.let { ISO_REGION_MAP[it] }
            val locality = listOf("city", "town", "village", "municipality", "hamlet")
                .firstNotNullOfOrNull { key ->
                    address?.optString(key)?.trim()?.takeIf { it.isNotEmpty() }
                }
            val rawProvince = listOf("province", "county")
                .firstNotNullOfOrNull { key ->
                    address?.optString(key)?.trim()?.takeIf { it.isNotEmpty() }
                }
                ?.removePrefixIgnoreCase("Provincia di ")
                ?.removePrefixIgnoreCase("Province of ")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val provinceOrTown = when {
                locality != null && rawProvince != null && !locality.equals(rawProvince, ignoreCase = true) ->
                    "$locality, $rawProvince"
                locality != null -> locality
                else -> rawProvince
            }
            return NominatimInfo(name = name, state = state, provinceOrTown = provinceOrTown)
        }
    }

    private fun String.removePrefixIgnoreCase(prefix: String): String =
        if (startsWith(prefix, ignoreCase = true)) substring(prefix.length) else this

    private fun fetchWikipediaSummaryBestEffort(
        latitude: Double,
        longitude: Double,
        lang: String,
    ): String? {
        return try {
            val geoUrl = "https://$lang.wikipedia.org/w/api.php".toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("list", "geosearch")
                .addQueryParameter("gscoord", String.format(Locale.US, "%.5f|%.5f", latitude, longitude))
                .addQueryParameter("gsradius", "2500")
                .addQueryParameter("gslimit", "1")
                .addQueryParameter("format", "json")
                .build()

            val geoRequest = Request.Builder()
                .url(geoUrl)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()

            val title = httpClient.newCall(geoRequest).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val arr = JSONObject(body)
                    .optJSONObject("query")
                    ?.optJSONArray("geosearch")
                    ?: return null
                if (arr.length() == 0) return null
                arr.optJSONObject(0)?.optString("title")?.trim()?.takeIf { it.isNotEmpty() }
            } ?: return null

            val encodedTitle = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
            val summaryRequest = Request.Builder()
                .url(summaryUrl)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()

            httpClient.newCall(summaryRequest).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val extract = JSONObject(body).optString("extract").trim()
                if (extract.isEmpty()) {
                    null
                } else if (extract.length > 340) {
                    extract.take(337).trimEnd() + "…"
                } else {
                    extract
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val NOMINATIM_URL = "https://nominatim.openstreetmap.org/reverse"
        private const val USER_AGENT = "SpiaggeItaliaAndroid/5.0 (https://github.com/robertino1509/ItalianBeaches-Android)"

        private val ISO_REGION_MAP = mapOf(
            "IT-65" to "ABRUZZO",
            "IT-77" to "BASILICATA",
            "IT-78" to "CALABRIA",
            "IT-72" to "CAMPANIA",
            "IT-45" to "EMILIA ROMAGNA",
            "IT-36" to "FRIULI VENEZIA GIULIA",
            "IT-62" to "LAZIO",
            "IT-42" to "LIGURIA",
            "IT-25" to "LOMBARDIA",
            "IT-57" to "MARCHE",
            "IT-67" to "MOLISE",
            "IT-21" to "PIEMONTE",
            "IT-75" to "PUGLIA",
            "IT-88" to "SARDEGNA",
            "IT-82" to "SICILIA",
            "IT-52" to "TOSCANA",
            "IT-32" to "TRENTINO ALTO ADIGE",
            "IT-55" to "UMBRIA",
            "IT-23" to "VALLE D'AOSTA",
            "IT-34" to "VENETO",
        )

        fun defaultOkHttpClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
    }
}
