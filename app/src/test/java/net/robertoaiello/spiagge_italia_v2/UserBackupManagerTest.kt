package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.local.BeachUserEntry
import net.robertoaiello.spiagge_italia_v2.data.local.BeachVisitBackupEntry
import net.robertoaiello.spiagge_italia_v2.data.local.CustomBeachEntry
import net.robertoaiello.spiagge_italia_v2.data.local.CustomBeachesBackupManager
import net.robertoaiello.spiagge_italia_v2.data.local.EditedBeachBackupData
import net.robertoaiello.spiagge_italia_v2.data.local.TripBackupEntry
import net.robertoaiello.spiagge_italia_v2.data.local.TripStopBackupEntry
import net.robertoaiello.spiagge_italia_v2.data.local.UserBackupManager
import net.robertoaiello.spiagge_italia_v2.data.remote.PlaceSuggestion
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCategory
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCondition
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.domain.model.MarineInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.beachDayScore
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesWeatherSeaFilter
import net.robertoaiello.spiagge_italia_v2.ui.custom.AutofillTextState
import net.robertoaiello.spiagge_italia_v2.ui.custom.applyPlaceSuggestionToText
import net.robertoaiello.spiagge_italia_v2.ui.custom.matchRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserBackupManagerTest {

    @Test
    fun `round-trip encodes and decodes user backup entries`() {
        val entries = listOf(
            BeachUserEntry(
                beachId = 1,
                isFavorite = true,
                userRating = 5,
                userNotes = "Parcheggio gratuito vicino alla pineta",
                isVisited = true,
                customCoverUrl = "https://example.com/custom.jpg",
                visitedAtEpochMs = 1755000000000L,
            ),
            BeachUserEntry(
                beachId = 1278,
                isFavorite = false,
                userRating = 4,
                userNotes = "Tramonto spettacolare",
            ),
        )

        val json = UserBackupManager.encodeBackup(entries, nowMs = 1700000000000L)
        val decoded = UserBackupManager.decodeBackup(json)

        assertEquals(3, decoded.schemaVersion)
        assertEquals(1700000000000L, decoded.exportedAtEpochMs)
        assertEquals(2, decoded.entries.size)
        assertTrue(decoded.entries[0].isFavorite)
        assertTrue(decoded.entries[0].isVisited)
        assertEquals(5, decoded.entries[0].userRating)
        assertEquals("https://example.com/custom.jpg", decoded.entries[0].customCoverUrl)
        assertEquals(1755000000000L, decoded.entries[0].visitedAtEpochMs)
        assertEquals(0L, decoded.entries[1].visitedAtEpochMs)
        assertEquals("Tramonto spettacolare", decoded.entries[1].userNotes)
    }

    @Test
    fun `safePhotoFileName rejects zip-slip traversal and invalid paths`() {
        assertEquals("beach_123.jpg", UserBackupManager.safePhotoFileName("photos/beach_123.jpg"))
        assertNull(UserBackupManager.safePhotoFileName("photos/../evil.jpg"))
        assertNull(UserBackupManager.safePhotoFileName("../evil.jpg"))
        assertNull(UserBackupManager.safePhotoFileName("other/beach.jpg"))
        assertNull(UserBackupManager.safePhotoFileName("photos/sub/beach.jpg"))
    }

    @Test
    fun `round-trip encodes and decodes custom beaches backup`() {
        val entries = listOf(
            CustomBeachEntry(
                name = "Caletta Segreta",
                description = "Acqua cristallina",
                regionId = 3,
                regionName = "Sardegna",
                province = "Sassari",
                latitude = 40.91234,
                longitude = 9.54321,
                typeIt = "Caletta",
                typeEn = "Cove",
                managementIt = "Libera",
                managementEn = "Free",
                services = "Parcheggio",
                isFavorite = true,
                userRating = 5,
                userNotes = "Ottima al mattino",
                customCoverUrl = "https://example.com/caletta.jpg",
                visitedAtEpochMs = 1756000000000L,
            ),
        )

        val json = CustomBeachesBackupManager.encodeCustomBeaches(entries, nowMs = 1700000001000L)
        val decoded = CustomBeachesBackupManager.decodeCustomBeaches(json)

        assertEquals(1, decoded.beaches.size)
        assertEquals("Caletta Segreta", decoded.beaches[0].name)
        assertEquals(40.91234, decoded.beaches[0].latitude, 0.00001)
        assertEquals("Sardegna", decoded.beaches[0].regionName)
        assertEquals("https://example.com/caletta.jpg", decoded.beaches[0].customCoverUrl)
        assertEquals(1756000000000L, decoded.beaches[0].visitedAtEpochMs)
    }

    @Test
    fun `round-trip encodes and decodes visits, edited catalog data, and trips`() {
        val entries = listOf(
            BeachUserEntry(
                beachId = 42,
                isFavorite = true,
                userRating = 5,
                userNotes = "Ottima al mattino",
                isVisited = true,
                visitedAtEpochMs = 1756000000000L,
                visits = listOf(
                    BeachVisitBackupEntry(1755000000000L, "Prima volta"),
                    BeachVisitBackupEntry(1756000000000L, "Mare calmo"),
                ),
                editedData = EditedBeachBackupData(
                    name = "Spiaggia Aggiornata",
                    description = "Descrizione aggiornata dall'utente",
                    regionId = 13,
                    regionName = "Sicilia",
                    province = "ME",
                    latitude = 38.1333,
                    longitude = 15.0525,
                    typeIt = "Spiaggia",
                    typeEn = "Beach",
                    managementIt = "Libera",
                    managementEn = "Free",
                    services = "Parcheggio",
                ),
            ),
        )
        val trips = listOf(
            TripBackupEntry(
                title = "Estate in Sicilia 2026",
                startDateEpochMs = 1754000000000L,
                endDateEpochMs = 1755000000000L,
                notes = "Settimana alle Eolie e Tindari",
                coverPhotoFileName = "trip_cover.jpg",
                stops = listOf(
                    TripStopBackupEntry(beachId = 42, stopOrder = 1, note = "Prima tappa"),
                ),
            ),
        )

        val json = UserBackupManager.encodeBackup(entries, emptyList(), trips, nowMs = 1756000000000L)
        val decoded = UserBackupManager.decodeBackup(json)

        assertEquals(3, decoded.schemaVersion)
        assertEquals(2, decoded.entries[0].visits.size)
        assertEquals("Mare calmo", decoded.entries[0].visits[1].note)
        assertEquals("Spiaggia Aggiornata", decoded.entries[0].editedData?.name)
        assertEquals(1, decoded.trips.size)
        assertEquals("Estate in Sicilia 2026", decoded.trips[0].title)
        assertEquals(1, decoded.trips[0].stops.size)
        assertEquals(42, decoded.trips[0].stops[0].beachId)
    }

    @Test
    fun `effectiveCoverUrl keeps catalog thumbnail stable unless custom cover is set`() {
        val baseCatalog = Beach(
            id = 1,
            regionId = 13,
            name = "Laghetti di Marinello",
            description = "",
            latitude = 38.13,
            longitude = 15.05,
            regionName = "Sicilia",
            province = "ME",
            type = "Spiaggia",
            typeRawEn = "Beach",
            crowding = "Alta",
            management = "Libera",
            managementRawEn = "Free",
            services = "",
            thumbnailAsset = "1286.jpg",
            isFavorite = false,
            coverImageUrl = "https://example.com/wikimedia-default.jpg",
        )
        assertNull(baseCatalog.effectiveCoverUrl)

        val withCustom = baseCatalog.copy(customCoverUrl = "https://example.com/user-chosen.jpg")
        assertEquals("https://example.com/user-chosen.jpg", withCustom.effectiveCoverUrl)

        val customPlaceNoAsset = baseCatalog.copy(thumbnailAsset = "")
        assertEquals("https://example.com/wikimedia-default.jpg", customPlaceNoAsset.effectiveCoverUrl)
    }

    @Test
    fun `matchesWeatherSeaFilter evaluates sunny and calm sea conditions`() {
        val sunnyCalm = WeatherInfo(
            temperatureCelsius = 27,
            apparentTemperatureCelsius = 28,
            tempMinCelsius = 20,
            tempMaxCelsius = 29,
            humidityPercent = 55,
            pressureHpa = 1016,
            windSpeedKmh = 8,
            windDirection = "NW",
            visibilityKm = 15.0,
            sunriseTime = "06:00",
            sunsetTime = "20:30",
            isDay = true,
            condition = WeatherCondition(R.string.wmo_clear, WeatherCategory.CLEAR),
            marine = MarineInfo(
                waveHeightMeters = 0.25,
                seaSurfaceTempCelsius = 24.5,
                waveDirection = "NW",
                wavePeriodSeconds = 4.0,
            ),
        )

        assertTrue(sunnyCalm.matchesWeatherSeaFilter(WeatherSeaFilter.SUNNY))
        assertTrue(sunnyCalm.matchesWeatherSeaFilter(WeatherSeaFilter.CALM_SEA))
        assertTrue(sunnyCalm.matchesWeatherSeaFilter(WeatherSeaFilter.SUNNY_AND_CALM))

        val roughRain = sunnyCalm.copy(
            condition = WeatherCondition(R.string.wmo_rain, WeatherCategory.RAIN),
            marine = sunnyCalm.marine?.copy(waveHeightMeters = 1.4),
        )
        assertFalse(roughRain.matchesWeatherSeaFilter(WeatherSeaFilter.SUNNY))
        assertFalse(roughRain.matchesWeatherSeaFilter(WeatherSeaFilter.CALM_SEA))
        assertFalse(roughRain.matchesWeatherSeaFilter(WeatherSeaFilter.SUNNY_AND_CALM))
        assertTrue(roughRain.matchesWeatherSeaFilter(WeatherSeaFilter.NONE))
        assertTrue(sunnyCalm.beachDayScore(3.0) > roughRain.beachDayScore(3.0))
    }

    @Test
    fun `applyPlaceSuggestionToText clears stale autofill fields when new point has no data`() {
        val afterPointA = AutofillTextState(
            name = "Spiaggia Vecchia",
            province = "Lecce",
            description = "Vecchia descrizione Wikipedia",
            nameEditedManually = false,
            descriptionEditedManually = false,
        )
        val pointBEmpty = PlaceSuggestion(
            suggestedName = null,
            regionName = "Puglia",
            province = "Gallipoli, Lecce",
            description = null,
        )

        val updated = applyPlaceSuggestionToText(afterPointA, pointBEmpty, forceOverwrite = false)
        assertEquals("", updated.name)
        assertEquals("", updated.description)
        assertEquals("Gallipoli, Lecce", updated.province)

        val manual = AutofillTextState(
            name = "Mia Caletta",
            province = "Lecce",
            description = "",
            nameEditedManually = true,
            descriptionEditedManually = false,
        )
        val preservedOnTap = applyPlaceSuggestionToText(manual, pointBEmpty, forceOverwrite = false)
        assertEquals("Mia Caletta", preservedOnTap.name)

        val overwrittenOnButton = applyPlaceSuggestionToText(manual, pointBEmpty, forceOverwrite = true)
        assertEquals("", overwrittenOnButton.name)
    }

    @Test
    fun `matchRegion resolves inland aliases and falls back by coordinates`() {
        val regions = listOf(
            Region(11, "PUGLIA", "puglia", "", 40.81, 17.13, 8, 100),
            Region(16, "LOMBARDIA", "lombardia", "", 45.65, 9.95, 8, 0),
            Region(18, "TRENTINO ALTO ADIGE", "trentino-alto-adige", "", 46.43, 11.35, 8, 0),
            Region(20, "VALLE D'AOSTA", "valle-daosta", "", 45.73, 7.32, 9, 0),
        )

        assertEquals("LOMBARDIA", matchRegion("Lombardy", 45.6, 9.9, regions)?.name)
        assertEquals("TRENTINO ALTO ADIGE", matchRegion("Trentino-Alto Adige/Südtirol", 46.4, 11.3, regions)?.name)
        assertEquals("VALLE D'AOSTA", matchRegion("Valle d'Aosta / Vallée d'Aoste", 45.7, 7.3, regions)?.name)
        assertEquals("PUGLIA", matchRegion("Apulia", 40.8, 17.1, regions)?.name)
        assertEquals("LOMBARDIA", matchRegion(null, 45.65, 9.95, regions)?.name)
        assertEquals(
            "spiagge_italia_backup_2026-12-23.json",
            UserBackupManager.datedBackupFileName("spiagge_italia_backup", "json", 1798038000000L),
        )
    }
}
