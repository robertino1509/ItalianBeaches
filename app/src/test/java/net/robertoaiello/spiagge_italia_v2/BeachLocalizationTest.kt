package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.local.BeachEntity
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.matchesFilter
import net.robertoaiello.spiagge_italia_v2.domain.model.toDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class BeachLocalizationTest {

    private val sampleEntity = BeachEntity(
        id = 1,
        regionId = 1,
        nameIt = "Alba Adriatica",
        nameEn = "Alba Adriatica",
        descriptionIt = "Descrizione italiana con accenti è à ò",
        descriptionEn = "English description",
        latitude = 42.8328,
        longitude = 13.9337,
        regionName = "Abruzzo",
        province = "TE",
        typeIt = "Spiaggia",
        typeEn = "Beach",
        crowding = "Media",
        managementIt = "Attrezzata e libera",
        managementEn = "Serviced & Free",
        servicesIt = "Parcheggio",
        servicesEn = "Parking",
        thumbnailAsset = "1_s.jpg",
        isFavorite = false,
    )

    @Test
    fun `uses Italian fields for Italian locale`() {
        val beach = sampleEntity.toDomain(Locale.ITALIAN)
        assertEquals("Descrizione italiana con accenti è à ò", beach.description)
        assertEquals("Spiaggia", beach.type)
        assertEquals("Attrezzata e libera", beach.management)
    }

    @Test
    fun `falls back to English fields for English and other locales`() {
        val enBeach = sampleEntity.toDomain(Locale.US)
        assertEquals("English description", enBeach.description)
        assertEquals("Beach", enBeach.type)

        val frBeach = sampleEntity.toDomain(Locale.FRENCH)
        assertEquals("English description", frBeach.description)
        assertEquals("Beach", frBeach.type)
        assertEquals("Serviced & Free", frBeach.management)
    }

    @Test
    fun `filter matching works consistently regardless of UI locale`() {
        val itBeach = sampleEntity.toDomain(Locale.ITALIAN)
        assertTrue(itBeach.matchesFilter(BeachFilter.BEACH))
        assertTrue(itBeach.matchesFilter(BeachFilter.FREE))
        assertTrue(itBeach.matchesFilter(BeachFilter.MANAGED))
        assertFalse(itBeach.matchesFilter(BeachFilter.COVE))
    }
}
