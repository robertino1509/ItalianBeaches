package net.robertoaiello.spiagge_italia_v2.data.remote

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachPhoto
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class WikimediaPhotosClient(
    private val httpClient: OkHttpClient = OpenMeteoClient.defaultOkHttpClient(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private data class CacheEntry(
        val photos: List<BeachPhoto>,
        val cachedAtMs: Long,
    )

    private val cache = ConcurrentHashMap<Int, CacheEntry>()

    suspend fun fetchBeachPhotos(
        beach: Beach,
        forceRefresh: Boolean = false,
    ): Result<List<BeachPhoto>> = withContext(Dispatchers.IO) {
        val now = clockMs()
        if (!forceRefresh) {
            val cached = cache[beach.id]
            if (cached != null && now - cached.cachedAtMs < CACHE_TTL_MS) {
                return@withContext Result.success(cached.photos)
            }
        }

        runCatching {
            val scoredMap = linkedMapOf<String, ScoredPhoto>()
            val wikiTitle = extractWikiTitle(beach.wikiUrl)

            val baseCandidates = listOfNotNull(
                wikiTitle,
                beach.name,
            ).distinct()

            val categoryTitles = buildList {
                for (c in baseCandidates) {
                    add("Category:Beaches of $c")
                    add("Category:$c")
                }
            }

            // Tier 1: Wikimedia Commons Categories (Beaches of X first, then X)
            for (catTitle in categoryTitles) {
                if (scoredMap.size >= MAX_PHOTOS) break
                for (sp in queryCommonsCategory(catTitle)) {
                    scoredMap.putIfAbsent(sp.photo.fullUrl, sp)
                }
            }

            // Tier 2: Wikipedia Page Images (when beach has a linked Wikipedia page)
            if (scoredMap.size < 6 && !wikiTitle.isNullOrBlank()) {
                val host = if (beach.wikiUrl.contains("en.wikipedia.org")) "en.wikipedia.org" else "it.wikipedia.org"
                for (sp in queryWikipediaImages(host, wikiTitle)) {
                    scoredMap.putIfAbsent(sp.photo.fullUrl, sp)
                }
            }

            // Tier 3: Wikimedia Commons Geosearch (best effort; skipped if CirrusSearch busy)
            if (scoredMap.size < 4) {
                for (sp in queryCommonsGeosearch(beach.latitude, beach.longitude)) {
                    scoredMap.putIfAbsent(sp.photo.fullUrl, sp)
                }
            }

            // Tier 4: Openverse API (strictly CC0 / PDM / CC-BY / CC-BY-SA, zero NC/ND)
            if (scoredMap.size < 6) {
                for (sp in queryOpenverse(beach.name, beach.regionName)) {
                    scoredMap.putIfAbsent(sp.photo.fullUrl, sp)
                }
            }

            val result = scoredMap.values
                .sortedByDescending { it.score }
                .map { it.photo }
                .take(MAX_PHOTOS)
            cache[beach.id] = CacheEntry(result, clockMs())
            result
        }
    }

    private fun queryCommonsCategory(categoryTitle: String): List<ScoredPhoto> {
        val url = COMMONS_API.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("generator", "categorymembers")
            .addQueryParameter("gcmtitle", categoryTitle)
            .addQueryParameter("gcmtype", "file")
            .addQueryParameter("gcmlimit", "15")
            .addQueryParameter("prop", "imageinfo")
            .addQueryParameter("iiprop", "url|mime|size|extmetadata")
            .addQueryParameter("iiurlwidth", "1080")
            .addQueryParameter("format", "json")
            .build()
        return executeAndParse(url)
    }

    private fun queryWikipediaImages(host: String, pageTitle: String): List<ScoredPhoto> {
        val url = "https://$host/w/api.php".toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("generator", "images")
            .addQueryParameter("titles", pageTitle)
            .addQueryParameter("gimlimit", "20")
            .addQueryParameter("prop", "imageinfo")
            .addQueryParameter("iiprop", "url|mime|size|extmetadata")
            .addQueryParameter("iiurlwidth", "1080")
            .addQueryParameter("format", "json")
            .build()
        return executeAndParse(url)
    }

    private fun queryCommonsGeosearch(latitude: Double, longitude: Double): List<ScoredPhoto> {
        val url = COMMONS_API.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("generator", "geosearch")
            .addQueryParameter("ggscoord", String.format(Locale.US, "%.5f|%.5f", latitude, longitude))
            .addQueryParameter("ggsradius", "1500")
            .addQueryParameter("ggsnamespace", "6")
            .addQueryParameter("ggslimit", "12")
            .addQueryParameter("prop", "imageinfo")
            .addQueryParameter("iiprop", "url|mime|size|extmetadata")
            .addQueryParameter("iiurlwidth", "1080")
            .addQueryParameter("format", "json")
            .build()
        return executeAndParse(url)
    }

    private fun queryOpenverse(beachName: String, regionName: String): List<ScoredPhoto> {
        val url = OPENVERSE_API.toHttpUrl().newBuilder()
            .addQueryParameter("q", "$beachName $regionName spiaggia")
            .addQueryParameter("license", "cc0,pdm,by,by-sa")
            .addQueryParameter("aspect_ratio", "wide")
            .addQueryParameter("page_size", "10")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body?.string() ?: return emptyList()
                parseOpenverseResults(body, beachName)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun executeAndParse(url: okhttp3.HttpUrl): List<ScoredPhoto> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body?.string() ?: return emptyList()
                parseScoredWikimediaPages(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    data class ScoredPhoto(
        val photo: BeachPhoto,
        val score: Int,
    )

    companion object {
        private const val COMMONS_API = "https://commons.wikimedia.org/w/api.php"
        private const val OPENVERSE_API = "https://api.openverse.org/v1/images/"
        private const val USER_AGENT = "SpiaggeItaliaApp/5.0 (https://www.robertoaiello.net/)"
        private const val CACHE_TTL_MS = 30 * 60 * 1000L
        private const val MAX_PHOTOS = 12
        private val ALLOWED_OPENVERSE_LICENSES = setOf("cc0", "pdm", "by", "by-sa")
        private val GENERIC_NAME_WORDS = setOf(
            "spiaggia", "lido", "marina", "cala", "baia", "di", "del", "della",
            "delle", "dei", "degli", "da", "la", "le", "il", "lo", "san", "santa",
        )

        private val EXCLUDED_KEYWORDS = listOf(
            // People & portraits
            "person", "people", "portrait", "ritratto", "man ", "woman", "uomo", "donna",
            "bambin", "child", "crowd", "folla", "festival", "concert", "premio", "award",
            "politician", "writer", "scrittore", "actor", "singer", "statue", "statua",
            "busto", "selfie", "swimmer", "bathers", "bagnanti", "biograph", "camilleri",
            // Animals, wildlife, aquariums & flora
            "animal", "bird", "uccell", "fish", "pesc", "acquario", "aquarium",
            "dog", "cane", "cat", "gatto", "horse", "cavall", "insect", "insett",
            "butterfly", "farfalla", "lizard", "lucertola", "turtle", "tartaruga",
            "jellyfish", "medusa", "flora", "plant", "pianta", "flower", "fiore",
            "botan", "herbarium", "fauna", "wildlife", "species", "ampelodesmos",
            "orchis", "pinus", "quercus",
            // Non-scenic / interiors / maps / artifacts
            "stemma", "coat_of_arms", "coat of arms", "map", "mappa", "locator",
            "flag", "bandiera", "logo", "icon", "gonfalone", "location", "position",
            "diagram", "chart", "interior", "interno", "museum", "museo", "fresco",
            "affresco", "painting", "dipinto", "mosaic", "mosaico", "coin", "moneta",
            "archaeolog", "reperto", "tomb", "tomba", "cemetery", "cimitero",
            "station", "stazione", "train", "treno", "highway", "autostrada",
            "sign", "cartello", "plaque", "targa", "book", "libro", "document",
            "poster", "manifesto", "stamp", "francobollo", "food", "cibo",
            "dish", "piatto", "wine", "vino",
        )

        private val SEA_KEYWORDS = listOf(
            "spiaggia", "spiagge", "beach", "beaches", "mare", "sea", "cala", "caletta",
            "cove", "baia", "bay", "costa", "coast", "litorale", "lido", "scogliera",
            "cliff", "falesia", "golfo", "gulf", "promontorio", "capo", "punta",
            "isola", "island", "lungomare", "seafront", "harbour", "harbor", "porto",
            "panorama", "panoramica", "waterfront", "riviera", "trabocco", "trabocchi", "dune",
        )

        private val HISTORIC_KEYWORDS = listOf(
            "centro storico", "historic center", "old town", "borgo", "village",
            "castello", "castle", "torre", "tower", "fortezza", "fortress",
            "piazza", "veduta", "skyline",
        )

        private val HTML_TAG_REGEX = Regex("<[^>]*>")
        private val WHITESPACE_REGEX = Regex("\\s+")

        fun extractWikiTitle(wikiUrl: String): String? {
            if (wikiUrl.isBlank()) return null
            val raw = Uri.decode(wikiUrl.substringAfterLast("/"))
            return raw.replace('_', ' ').takeIf { it.isNotBlank() }
        }

        fun stripHtml(input: String): String =
            input.replace(HTML_TAG_REGEX, " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace(WHITESPACE_REGEX, " ")
                .trim()

        fun parseWikimediaPages(rawJson: String): List<BeachPhoto> =
            parseScoredWikimediaPages(rawJson)
                .sortedByDescending { it.score }
                .map { it.photo }

        fun parseScoredWikimediaPages(rawJson: String): List<ScoredPhoto> {
            val root = Json.parseToJsonElement(rawJson).jsonObject
            if (root.containsKey("error")) return emptyList()
            val pagesObj = root["query"]?.jsonObject?.get("pages")?.jsonObject ?: return emptyList()

            val results = mutableListOf<ScoredPhoto>()
            for ((_, element) in pagesObj) {
                val page = element as? JsonObject ?: continue
                val rawTitle = page["title"]?.jsonPrimitive?.content.orEmpty()
                val cleanTitle = rawTitle.removePrefix("File:").substringBeforeLast('.').replace('_', ' ').trim()

                val imageInfoArr = page["imageinfo"]?.jsonArray ?: continue
                val info = imageInfoArr.firstOrNull()?.jsonObject ?: continue

                val mime = info["mime"]?.jsonPrimitive?.content.orEmpty()
                if (mime != "image/jpeg" && mime != "image/webp") continue

                val width = info["width"]?.jsonPrimitive?.intOrNull ?: 0
                val height = info["height"]?.jsonPrimitive?.intOrNull ?: 0
                if (width < 400 || height < 250) continue

                val extMeta = info["extmetadata"]?.jsonObject
                val categories = stripHtml(
                    extMeta?.get("Categories")?.jsonObject?.get("value")?.jsonPrimitive?.content.orEmpty(),
                )
                val description = stripHtml(
                    extMeta?.get("ImageDescription")?.jsonObject?.get("value")?.jsonPrimitive?.content.orEmpty(),
                )
                val searchableText = "$cleanTitle $categories $description".lowercase(Locale.ROOT)

                if (EXCLUDED_KEYWORDS.any { searchableText.contains(it) }) continue

                var score = 0
                if (SEA_KEYWORDS.any { searchableText.contains(it) }) {
                    score += 10
                }
                if (HISTORIC_KEYWORDS.any { searchableText.contains(it) }) {
                    score += 3
                }
                if (score == 0) continue
                if (width >= height) {
                    score += 2
                }

                val fullUrl = info["thumburl"]?.jsonPrimitive?.content
                    ?: info["url"]?.jsonPrimitive?.content
                    ?: continue

                val author = stripHtml(
                    extMeta?.get("Artist")?.jsonObject?.get("value")?.jsonPrimitive?.content.orEmpty(),
                )
                val license = stripHtml(
                    extMeta?.get("LicenseShortName")?.jsonObject?.get("value")?.jsonPrimitive?.content.orEmpty(),
                )

                results.add(
                    ScoredPhoto(
                        photo = BeachPhoto(
                            thumbnailUrl = fullUrl,
                            fullUrl = fullUrl,
                            title = cleanTitle,
                            author = author,
                            license = license,
                        ),
                        score = score,
                    ),
                )
            }
            return results
        }

        fun parseOpenverseResults(rawJson: String, beachName: String): List<ScoredPhoto> {
            val root = Json.parseToJsonElement(rawJson).jsonObject
            val items = root["results"]?.jsonArray ?: return emptyList()

            val beachTokens = beachName.lowercase(Locale.ROOT)
                .split(Regex("[^a-zàèéìòóù]+"))
                .filter { it.length >= 4 && it !in GENERIC_NAME_WORDS }

            val results = mutableListOf<ScoredPhoto>()
            for (element in items) {
                val obj = element as? JsonObject ?: continue
                val licenseRaw = obj["license"]?.jsonPrimitive?.content?.lowercase(Locale.ROOT).orEmpty()
                if (licenseRaw !in ALLOWED_OPENVERSE_LICENSES) continue

                val width = obj["width"]?.jsonPrimitive?.intOrNull ?: 0
                val height = obj["height"]?.jsonPrimitive?.intOrNull ?: 0
                if (width < 400 || height < 250) continue

                val fullUrl = obj["url"]?.jsonPrimitive?.content.orEmpty()
                if (!fullUrl.startsWith("https://")) continue
                val thumbUrl = obj["thumbnail"]?.jsonPrimitive?.content?.takeIf { it.startsWith("https://") }
                    ?: fullUrl

                val title = stripHtml(obj["title"]?.jsonPrimitive?.content.orEmpty())
                val tagNames = obj["tags"]?.jsonArray
                    ?.mapNotNull { (it as? JsonObject)?.get("name")?.jsonPrimitive?.content }
                    ?.joinToString(" ")
                    .orEmpty()
                val searchable = "$title $tagNames".lowercase(Locale.ROOT)

                if (EXCLUDED_KEYWORDS.any { searchable.contains(it) }) continue
                if (beachTokens.isNotEmpty() && beachTokens.none { searchable.contains(it) }) continue

                var score = 0
                if (SEA_KEYWORDS.any { searchable.contains(it) }) score += 10
                if (HISTORIC_KEYWORDS.any { searchable.contains(it) }) score += 3
                if (score == 0) continue
                if (width >= height) score += 2

                val author = stripHtml(obj["creator"]?.jsonPrimitive?.content.orEmpty())
                val licenseLabel = when (licenseRaw) {
                    "cc0" -> "CC0"
                    "pdm" -> "Public Domain"
                    else -> "CC ${licenseRaw.uppercase(Locale.ROOT)}"
                }

                results.add(
                    ScoredPhoto(
                        photo = BeachPhoto(
                            thumbnailUrl = thumbUrl,
                            fullUrl = fullUrl,
                            title = title,
                            author = author,
                            license = licenseLabel,
                        ),
                        score = score,
                    ),
                )
            }
            return results
        }
    }
}
