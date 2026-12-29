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
data class BeachVisitBackupEntry(
    val visitedAtEpochMs: Long,
    val note: String = "",
)

@Serializable
data class EditedBeachBackupData(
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
)

@Serializable
data class TripStopBackupEntry(
    val beachId: Int,
    val stopOrder: Int = 0,
    val visitedAtEpochMs: Long = 0L,
    val note: String = "",
)

@Serializable
data class TripBackupEntry(
    val title: String,
    val startDateEpochMs: Long = 0L,
    val endDateEpochMs: Long = 0L,
    val notes: String = "",
    val coverPhotoFileName: String = "",
    val createdAtEpochMs: Long = 0L,
    val stops: List<TripStopBackupEntry> = emptyList(),
)

@Serializable
data class BeachUserBackup(
    val schemaVersion: Int = 3,
    val exportedAtEpochMs: Long,
    val entries: List<BeachUserEntry>,
    val customBeaches: List<CustomBeachEntry> = emptyList(),
    val trips: List<TripBackupEntry> = emptyList(),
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
    val visits: List<BeachVisitBackupEntry> = emptyList(),
    val editedData: EditedBeachBackupData? = null,
)

object UserBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encodeBackup(
        entries: List<BeachUserEntry>,
        customBeaches: List<CustomBeachEntry> = emptyList(),
        trips: List<TripBackupEntry> = emptyList(),
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val payload = BeachUserBackup(
            schemaVersion = 3,
            exportedAtEpochMs = nowMs,
            entries = entries,
            customBeaches = customBeaches,
            trips = trips,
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
        val visitsByBeach = dao.getAllVisits().groupBy { it.beachId }
        val entries = customized.map { entity ->
            BeachUserEntry(
                beachId = entity.id,
                isFavorite = entity.isFavorite,
                userRating = entity.userRating,
                userNotes = entity.userNotes,
                isVisited = entity.isVisited,
                customCoverUrl = entity.customCoverUrl,
                visitedAtEpochMs = entity.visitedAtEpochMs,
                visits = visitsByBeach[entity.id].orEmpty().map {
                    BeachVisitBackupEntry(visitedAtEpochMs = it.visitedAtEpochMs, note = it.note)
                },
                editedData = if (entity.isUserEdited) entity.toEditedBackupData() else null,
            )
        }
        val customEntities = dao.getUserAddedBeaches()
        val customEntries = customEntities.map { entity ->
            entity.toCustomBeachEntry(includePhotos = false).copy(
                visits = visitsByBeach[entity.id].orEmpty().map {
                    BeachVisitBackupEntry(visitedAtEpochMs = it.visitedAtEpochMs, note = it.note)
                },
            )
        }
        val trips = buildTripBackupEntries(dao, collectCoverPhoto = null)
        return encodeBackup(entries, customEntries, trips) to (entries.size + customEntries.size + trips.size)
    }

    suspend fun exportFullZip(dao: SpiaggeDao, outputStream: OutputStream): BackupStats {
        val customized = dao.getUserCustomizedBeaches()
        val customEntities = dao.getUserAddedBeaches()
        val visitsByBeach = dao.getAllVisits().groupBy { it.beachId }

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
                visits = visitsByBeach[entity.id].orEmpty().map {
                    BeachVisitBackupEntry(visitedAtEpochMs = it.visitedAtEpochMs, note = it.note)
                },
                editedData = if (entity.isUserEdited) entity.toEditedBackupData() else null,
            )
        }
        val customEntries = customEntities.map { entity ->
            entity.toCustomBeachEntry(includePhotos = false).copy(
                photoFileNames = collectPhotos(entity.localPhotoPath),
                visits = visitsByBeach[entity.id].orEmpty().map {
                    BeachVisitBackupEntry(visitedAtEpochMs = it.visitedAtEpochMs, note = it.note)
                },
            )
        }
        val trips = buildTripBackupEntries(dao) { path ->
            collectPhotos(path).firstOrNull().orEmpty()
        }

        val jsonText = encodeBackup(entries, customEntries, trips)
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
            beachesCount = entries.size + customEntries.size + trips.size,
            photosCount = photoFilesByName.size,
        )
    }

    suspend fun importFromJson(rawJson: String, dao: SpiaggeDao): Int {
        val backup = decodeBackup(rawJson)
        var count = 0
        for (entry in backup.entries) {
            restoreEntry(entry, emptyMap(), dao)
            count++
        }
        if (backup.customBeaches.isNotEmpty()) {
            count += CustomBeachesBackupManager.importEntries(backup.customBeaches, dao, emptyMap())
        }
        if (backup.trips.isNotEmpty()) {
            count += importTrips(backup.trips, dao, emptyMap())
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
            restoreEntry(entry, extractedPhotos, dao)
            beachesCount++
        }

        if (backup.customBeaches.isNotEmpty()) {
            beachesCount += CustomBeachesBackupManager.importEntries(
                entries = backup.customBeaches,
                dao = dao,
                extractedPhotos = extractedPhotos,
            )
        }

        if (backup.trips.isNotEmpty()) {
            beachesCount += importTrips(backup.trips, dao, extractedPhotos)
        }

        return BackupStats(
            beachesCount = beachesCount,
            photosCount = extractedPhotos.size,
        )
    }

    private suspend fun restoreEntry(
        entry: BeachUserEntry,
        extractedPhotos: Map<String, String>,
        dao: SpiaggeDao,
    ) {
        val edited = entry.editedData
        if (edited != null) {
            val existing = dao.getBeachById(entry.beachId)
            if (existing != null) {
                val resolvedPaths = entry.photoFileNames.mapNotNull { extractedPhotos[it] }
                val photoPath = if (resolvedPaths.isNotEmpty()) {
                    resolvedPaths.distinct().joinToString("\n")
                } else {
                    existing.localPhotoPath
                }
                dao.upsertBeach(
                    existing.copy(
                        regionId = edited.regionId,
                        regionName = edited.regionName,
                        nameIt = edited.name.trim(),
                        nameEn = edited.name.trim(),
                        descriptionIt = edited.description.trim(),
                        descriptionEn = edited.description.trim(),
                        province = edited.province.trim(),
                        latitude = edited.latitude,
                        longitude = edited.longitude,
                        typeIt = edited.typeIt,
                        typeEn = edited.typeEn,
                        managementIt = edited.managementIt,
                        managementEn = edited.managementEn,
                        servicesIt = edited.services.trim(),
                        servicesEn = edited.services.trim(),
                        isFavorite = entry.isFavorite,
                        userRating = entry.userRating.coerceIn(0, 5),
                        userNotes = entry.userNotes.trim(),
                        isVisited = entry.isVisited,
                        customCoverUrl = resolveRestoredCoverUrl(entry.customCoverUrl, extractedPhotos),
                        visitedAtEpochMs = entry.visitedAtEpochMs.coerceAtLeast(0L),
                        localPhotoPath = photoPath,
                        isUserEdited = true,
                    ),
                )
            }
        } else {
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
        }

        if (entry.visits.isNotEmpty()) {
            dao.deleteVisitsForBeach(entry.beachId)
            for (v in entry.visits) {
                dao.insertVisit(
                    BeachVisitEntity(
                        beachId = entry.beachId,
                        visitedAtEpochMs = v.visitedAtEpochMs.coerceAtLeast(0L),
                        note = v.note.trim(),
                    ),
                )
            }
        } else if (entry.isVisited && dao.getVisitsForBeach(entry.beachId).isEmpty()) {
            dao.insertVisit(
                BeachVisitEntity(
                    beachId = entry.beachId,
                    visitedAtEpochMs = entry.visitedAtEpochMs.coerceAtLeast(0L),
                    note = "",
                ),
            )
        }
    }

    private suspend fun buildTripBackupEntries(
        dao: SpiaggeDao,
        collectCoverPhoto: ((String) -> String)?,
    ): List<TripBackupEntry> {
        val trips = dao.getAllTrips()
        if (trips.isEmpty()) return emptyList()
        val stopsByTrip = dao.getAllTripStops().groupBy { it.tripId }
        return trips.map { trip ->
            val coverName = if (collectCoverPhoto != null && trip.coverPhotoPath.isNotBlank()) {
                collectCoverPhoto(trip.coverPhotoPath)
            } else {
                ""
            }
            TripBackupEntry(
                title = trip.title,
                startDateEpochMs = trip.startDateEpochMs,
                endDateEpochMs = trip.endDateEpochMs,
                notes = trip.notes,
                coverPhotoFileName = coverName,
                createdAtEpochMs = trip.createdAtEpochMs,
                stops = stopsByTrip[trip.id].orEmpty().map { stop ->
                    TripStopBackupEntry(
                        beachId = stop.beachId,
                        stopOrder = stop.stopOrder,
                        visitedAtEpochMs = stop.visitedAtEpochMs,
                        note = stop.note,
                    )
                },
            )
        }
    }

    private suspend fun importTrips(
        trips: List<TripBackupEntry>,
        dao: SpiaggeDao,
        extractedPhotos: Map<String, String>,
    ): Int {
        val existingKeys = dao.getAllTrips().mapTo(mutableSetOf()) {
            "${it.title.trim().lowercase()}|${it.startDateEpochMs}|${it.endDateEpochMs}"
        }
        var imported = 0
        for (trip in trips) {
            val cleanTitle = trip.title.trim()
            if (cleanTitle.isEmpty()) continue
            val key = "${cleanTitle.lowercase()}|${trip.startDateEpochMs}|${trip.endDateEpochMs}"
            if (!existingKeys.add(key)) continue
            val coverPath = trip.coverPhotoFileName.takeIf { it.isNotBlank() }?.let { extractedPhotos[it] }.orEmpty()
            val newTripId = dao.upsertTrip(
                TripEntity(
                    title = cleanTitle,
                    startDateEpochMs = trip.startDateEpochMs,
                    endDateEpochMs = trip.endDateEpochMs,
                    notes = trip.notes.trim(),
                    coverPhotoPath = coverPath,
                    createdAtEpochMs = trip.createdAtEpochMs,
                ),
            )
            for (stop in trip.stops) {
                dao.insertTripStop(
                    TripStopEntity(
                        tripId = newTripId,
                        beachId = stop.beachId,
                        stopOrder = stop.stopOrder,
                        visitedAtEpochMs = stop.visitedAtEpochMs,
                        note = stop.note.trim(),
                    ),
                )
            }
            imported++
        }
        return imported
    }
}

private fun BeachEntity.toEditedBackupData(): EditedBeachBackupData =
    EditedBeachBackupData(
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
    )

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
    val visits: List<BeachVisitBackupEntry> = emptyList(),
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
            val newBeachId = nextId++
            dao.upsertBeach(
                BeachEntity(
                    id = newBeachId,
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
            for (v in entry.visits) {
                dao.insertVisit(
                    BeachVisitEntity(
                        beachId = newBeachId,
                        visitedAtEpochMs = v.visitedAtEpochMs.coerceAtLeast(0L),
                        note = v.note.trim(),
                    ),
                )
            }
            imported++
        }
        return imported
    }
}
