package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.domain.model.ItalianSeaMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class ItalianSeaMapperTest {

    @Test
    fun `maps coastal regions to expected Italian sea basins`() {
        assertEquals(
            R.string.sea_adriatic,
            ItalianSeaMapper.seaNameRes("Abruzzo", "TE", 42.83, 13.93),
        )
        assertEquals(
            R.string.sea_ligurian,
            ItalianSeaMapper.seaNameRes("Liguria", "GE", 44.33, 9.21),
        )
        assertEquals(
            R.string.sea_tyrrhenian,
            ItalianSeaMapper.seaNameRes("Campania", "NA", 40.63, 14.38),
        )
        assertEquals(
            R.string.sea_ionian,
            ItalianSeaMapper.seaNameRes("Puglia", "TA", 40.47, 17.23),
        )
        assertEquals(
            R.string.sea_sardinia,
            ItalianSeaMapper.seaNameRes("Sardegna", "OR", 39.90, 8.40),
        )
    }
}
