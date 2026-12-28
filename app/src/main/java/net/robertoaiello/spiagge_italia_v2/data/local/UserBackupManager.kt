package net.robertoaiello.spiagge_italia_v2.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupStats(
    val beachesCount: Int,
    val photosCount: Int,
)

@Serializable
data class BeachUserBackup(
    val schemaVersion: Int = 2,
    val exportedAtEpochMs: Long,
    val entries: List<BeachUserEntry>,
    val customBeaches: List<CustomBeachEntry> = emptyList(),
)

@Serializable
data class BeachUserEntry(
    val beachId: Int,
    val isFavorite: Boolean,
    val userRating: Int,
    val userNotes: String,
    val photoFileNames: List<String> = emptyList(),
    val isVisited: Boolean = false,
    val customCoverUrl: String = "",
    val visitedAtEpochMs: Long = 0L,
)

object UserBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encodeBackup(
        entries: List<BeachUserEntry>,
        customBeaches: List<CustomBeachEntry> = emptyList(),
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val payload = BeachUserBackup(
            schemaVersion = 2,
            exportedAtEpochMs = nowMs,
            entries = entries,
            customBeaches = customBeaches,
        )
        return json.encodeToString(BeachUserBackup.serializer(), payload)
    }

    fun decodeBackup(rawJson: String): BeachUserBackup =
        json.decodeFromString(BeachUserBackup.serializer(), rawJson)

    fun datedBackupFileName(
        prefix: String,
        extension: String,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date(nowMs))
        return "${prefix}_$dateStr.$extension"
    }

    fun safePhotoFileName(entryName: String): String? {
        if (!entryName.startsWith("photos/")) return null
        val fileName = entryName.removePrefix("photos/")
        if (fileName.isEmpty() ||
            fileName.contains("..") ||
            fileName.contains('/') ||
            fileName.contains('\\')
        ) {
            return null
        }
        return fileName
    }

    fun resolveRestoredCoverUrl(
        rawUrl: String,
        extractedPhotos: Map<String, String>,
    ): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val fileName = trimmed.substringAfterLast('/')
        val extractedPath = extractedPhotos[fileName]
        if (extractedPath != null) {
            return File(extractedPath).toURI().toString()
        }
        val localFile = runCatching {
            if (trimmed.startsWith("file:", ignoreCase = true)) {
                File(java.net.URI(trimmed))
            } else {
                File(trimmed)
            }
        }.getOrNull()
        return if (localFile != null && localFile.exists()) {
            localFile.toURI().toString()
        } else {
            ""
        }
    }

    suspend fun exportToJson(dao: SpiaggeDao): Pair<String, Int> {
        val customized = dao.getUserCustomizedBeaches()
        val entries = customized.map { entity ->
            BeachUserEntry(
                beachId = entity.id,
                isFavorite = entity.isFavorite,
                userRating = entity.userRating,
                userNotes = entity.userNotes,
                isVisited = entity.isVisited,
                customCoverUrl = entity.customCoverUrl,
                visitedAtEpochMs = entity.visitedAtEpochMs,
            )
        }
        val customEntities = dao.getUserAddedBeaches()
        val customEntries = customEntities.map { it.toCustomBeachEntry(includePhotos = false) }
        return encodeBackup(entries, customEntries) to (entries.size + customEntries.size)
    }

    suspend fun exportFullZip(dao: SpiaggeDao, outputStream: OutputStream): BackupStats {
        val customized = dao.getUserCustomizedBeaches()
        val customEntities = dao.getUserAddedBeaches()

        val photoFilesByName = linkedMapOf<String, File>()

        fun collectPhotos(rawPaths: String): List<String> {
            val names = mutableListOf<String>()
            for (line in rawPaths.lineSequence()) {
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                val file = File(trimmed)
                if (file.exists() && file.isFile) {
                    val fileName = file.name
                    photoFilesByName.putIfAbsent(fileName, file)
                    names.add(fileName)
                }
            }
            return names.distinct()
        }

        val entries = customized.map { entity ->
            BeachUserEntry(
                beachId = entity.id,
                isFavorite = entity.isFavorite,
                userRating = entity.userRating,
                userNotes = entity.userNotes,
                photoFileNames = collectPhotos(entity.localPhotoPath),
                isVisited = entity.isVisited,
                customCoverUrl = entity.customCoverUrl,
                visitedAtEpochMs = entity.visitedAtEpochMs,
            )
        }
        val customEntries = customEntities.map { entity ->
            entity.toCustomBeachEntry(includePhotos = false).copy(
                photoFileNames = collectPhotos(entity.localPhotoPath),
            )
        }

        val jsonText = encodeBackup(entries, customEntries)
        ZipOutputStream(outputStream.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            zip.write(jsonText.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            for ((fileName, file) in photoFilesByName) {
                zip.putNextEntry(ZipEntry("photos/$fileName"))
                file.inputStream().use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        }

        return BackupStats(
            beachesCount = entries.size + customEntries.size,
            photosCount = photoFilesByName.size,
        )
    }

    suspend fun importFromJson(rawJson: String, dao: SpiaggeDao): Int {
        val backup = decodeBackup(rawJson)
        var count = 0
        for (entry in backup.entries) {
            dao.restoreUserEntry(
                beachId = entry.beachId,
                isFavorite = entry.isFavorite,
                rating = entry.userRating.coerceIn(0, 5),
                notes = entry.userNotes.trim(),
                isVisited = entry.isVisited,
                customCoverUrl = resolveRestoredCoverUrl(entry.customCoverUrl, emptyMap()),
                visitedAtEpochMs = entry.visitedAtEpochMs.coerceAtLeast(0L),
            )
            count++
        }
        if (backup.customBeaches.isNotEmpty()) {
            count += CustomBeachesBackupManager.importEntries(backup.customBeaches, dao, emptyMap())
        }
        return count
    }

    suspend fun importAutoDetect(
        inputStream: InputStream,
        photosDir: File,
        dao: SpiaggeDao,
    ): BackupStats {
        val bytes = inputStream.readBytes()
        val isZip = bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        if (!isZip) {
            val count = importFromJson(bytes.toString(Charsets.UTF_8), dao)
            return BackupStats(beachesCount = count, photosCount = 0)
        }

        photosDir.mkdirs()
        var backupJson: String? = null
        val extractedPhotos = mutableMapOf<String, String>()

        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    if (entry.name == "backup.json") {
                        backupJson = zip.readBytes().toString(Charsets.UTF_8)
                    } else {
                        val safeName = safePhotoFileName(entry.name)
                        if (safeName != null) {
                            val outFile = File(photosDir, safeName)
                            outFile.outputStream().use { out -> zip.copyTo(out) }
                            extractedPhotos[safeName] = outFile.absolutePath
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val raw = backupJson ?: error("Missing backup.json inside ZIP")
        val backup = decodeBackup(raw)
        var beachesCount = 0

        for (entry in backup.entries) {
            dao.restoreUserEntry(
                beachId = entry.beachId,
                isFavorite = entry.isFavorite,
                rating = entry.userRating.coerceIn(0, 5),
                notes = entry.userNotes.trim(),
                isVisited = entry.isVisited,
                customCoverUrl = resolveRestoredCoverUrl(entry.customCoverUrl, extractedPhotos),
                visitedAtEpochMs = entry.visitedAtEpochMs.coerceAtLeast(0L),
            )
            val resolvedPaths = entry.photoFileNames.mapNotNull { extractedPhotos[it] }
            if (resolvedPaths.isNotEmpty()) {
                dao.updateLocalPhotoPath(entry.beachId, resolvedPaths.distinct().joinToString("\n"))
            }
            beachesCount++
        }

        if (backup.customBeaches.isNotEmpty()) {
            beachesCount += CustomBeachesBackupManager.importEntries(
                entries = backup.customBeaches,
                dao = dao,
                extractedPhotos = extractedPhotos,
            )
        }

        return BackupStats(
            beachesCount = beachesCount,
            photosCount = extractedPhotos.size,
        )
    }
}

private fun BeachEntity.toCustomBeachEntry(includePhotos: Boolean): CustomBeachEntry =
    CustomBeachEntry(
        name = nameIt,
        description = descriptionIt,
        regionId = regionId,
        regionName = regionName,
        province = province,
        latitude = latitude,
        longitude = longitude,
        typeIt = typeIt,
        typeEn = typeEn,
        managementIt = managementIt,
        managementEn = managementEn,
        services = servicesIt,
        isFavorite = isFavorite,
        userRating = userRating,
        userNotes = userNotes,
        isVisited = isVisited,
        customCoverUrl = customCoverUrl,
        visitedAtEpochMs = visitedAtEpochMs,
        photoFileNames = if (includePhotos) {
            localPhotoPath.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { File(it).name }
                .toList()
        } else {
            emptyList()
        },
    )

@Serializable
data class CustomBeachesBackup(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val beaches: List<CustomBeachEntry>,
)

@Serializable
data class CustomBeachEntry(
    val name: String,
    val description: String = "",
    val regionId: Int,
    val regionName: String,
    val province: String = "",
    val latitude: Double,
    val longitude: Double,
    val typeIt: String = "",
    val typeEn: String = "",
    val managementIt: String = "",
    val managementEn: String = "",
    val services: String = "",
    val isFavorite: Boolean = false,
    val userRating: Int = 0,
    val userNotes: String = "",
    val photoFileNames: List<String> = emptyList(),
    val isVisited: Boolean = false,
    val customCoverUrl: String = "",
    val visitedAtEpochMs: Long = 0L,
)

object CustomBeachesBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encodeCustomBeaches(
        beaches: List<CustomBeachEntry>,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val payload = CustomBeachesBackup(
            schemaVersion = 1,
            exportedAtEpochMs = nowMs,
            beaches = beaches,
        )
        return json.encodeToString(CustomBeachesBackup.serializer(), payload)
    }

    fun decodeCustomBeaches(rawJson: String): CustomBeachesBackup =
        json.decodeFromString(CustomBeachesBackup.serializer(), rawJson)

    suspend fun exportToJson(dao: SpiaggeDao): Pair<String, Int> {
        val custom = dao.getUserAddedBeaches()
        val entries = custom.map { it.toCustomBeachEntry(includePhotos = false) }
        return encodeCustomBeaches(entries) to entries.size
    }

    suspend fun importFromJson(rawJson: String, dao: SpiaggeDao): Int {
        val backup = decodeCustomBeaches(rawJson)
        return importEntries(backup.beaches, dao, emptyMap())
    }

    suspend fun importEntries(
        entries: List<CustomBeachEntry>,
        dao: SpiaggeDao,
        extractedPhotos: Map<String, String>,
    ): Int {
        val existing = dao.getUserAddedBeaches()
        val existingKeys = existing.mapTo(mutableSetOf()) {
            "${it.nameIt.trim().lowercase()}|${"%.4f".format(it.latitude)}|${"%.4f".format(it.longitude)}"
        }
        var nextId = maxOf(dao.getMaxBeachId(), 100_000) + 1
        var imported = 0
        for (entry in entries) {
            val cleanName = entry.name.trim()
            if (cleanName.isEmpty()) continue
            val key = "${cleanName.lowercase()}|${"%.4f".format(entry.latitude)}|${"%.4f".format(entry.longitude)}"
            if (!existingKeys.add(key)) continue
            val resolvedPhotoPath = entry.photoFileNames
                .mapNotNull { extractedPhotos[it] }
                .distinct()
                .joinToString("\n")
            dao.upsertBeach(
                BeachEntity(
                    id = nextId++,
                    regionId = entry.regionId,
                    nameIt = cleanName,
                    nameEn = cleanName,
                    descriptionIt = entry.description.trim(),
                    descriptionEn = entry.description.trim(),
                    latitude = entry.latitude,
                    longitude = entry.longitude,
                    regionName = entry.regionName,
                    province = entry.province.trim(),
                    typeIt = entry.typeIt,
                    typeEn = entry.typeEn,
                    crowding = "Media",
                    managementIt = entry.managementIt,
                    managementEn = entry.managementEn,
                    servicesIt = entry.services.trim(),
                    servicesEn = entry.services.trim(),
                    thumbnailAsset = "",
                    isFavorite = entry.isFavorite,
                    userRating = entry.userRating.coerceIn(0, 5),
                    userNotes = entry.userNotes.trim(),
                    isUserAdded = true,
                    localPhotoPath = resolvedPhotoPath,
                    isVisited = entry.isVisited,
                    customCoverUrl = UserBackupManager.resolveRestoredCoverUrl(entry.customCoverUrl, extractedPhotos),
                    visitedAtEpochMs = entry.visitedAtEpochMs.coerceAtLeast(0L),
                ),
            )
            imported++
        }
        return imported
    }
}
