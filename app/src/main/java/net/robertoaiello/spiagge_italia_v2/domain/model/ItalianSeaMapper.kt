package net.robertoaiello.spiagge_italia_v2.domain.model

import androidx.annotation.StringRes
import net.robertoaiello.spiagge_italia_v2.R

object ItalianSeaMapper {

    @StringRes
    fun seaNameRes(beach: Beach): Int {
        val typeLower = beach.type.trim().lowercase()
        val nameLower = beach.name.trim().lowercase()
        if (typeLower.contains("lago") ||
            typeLower.contains("lake") ||
            nameLower.contains("lago ") ||
            nameLower.contains("lake ")
        ) {
            return R.string.sea_lake
        }
        return seaNameRes(
            regionName = beach.regionName,
            province = beach.province,
            latitude = beach.latitude,
            longitude = beach.longitude,
        )
    }

    @StringRes
    fun seaNameRes(
        regionName: String,
        province: String,
        latitude: Double,
        longitude: Double,
    ): Int {
        val reg = regionName.trim().lowercase()
        val prov = province.trim().uppercase()

        return when {
            reg.contains("lombardia") ||
                reg.contains("piemonte") ||
                reg.contains("trentino") ||
                reg.contains("umbria") ||
                reg.contains("aosta") ||
                prov in setOf("BL", "VR", "AQ", "RI", "FI", "BO", "PN", "BI") -> R.string.sea_lake
            reg.contains("liguria") -> R.string.sea_ligurian
            reg.contains("veneto") ||
                reg.contains("friuli") ||
                reg.contains("emilia") ||
                reg.contains("marche") ||
                reg.contains("abruzzo") ||
                reg.contains("molise") -> R.string.sea_adriatic
            reg.contains("campania") ||
                reg.contains("lazio") ||
                reg.contains("toscana") -> R.string.sea_tyrrhenian
            reg.contains("puglia") -> {
                if (prov in setOf("TA") || (prov == "LE" && longitude < 18.36 && latitude < 40.2)) {
                    R.string.sea_ionian
                } else {
                    R.string.sea_adriatic
                }
            }
            reg.contains("basilicata") -> {
                if (prov == "PZ" || longitude < 16.0) R.string.sea_tyrrhenian else R.string.sea_ionian
            }
            reg.contains("calabria") -> {
                if (prov in setOf("KR", "CZ", "RC") && longitude > 16.05) {
                    R.string.sea_ionian
                } else {
                    R.string.sea_tyrrhenian
                }
            }
            reg.contains("sardegna") -> {
                if (longitude >= 9.35) R.string.sea_tyrrhenian else R.string.sea_sardinia
            }
            reg.contains("sicilia") -> {
                when {
                    latitude >= 37.85 && longitude < 15.6 -> R.string.sea_tyrrhenian
                    longitude >= 14.9 -> R.string.sea_ionian
                    else -> R.string.sea_sicily
                }
            }
            else -> R.string.sea_tyrrhenian
        }
    }
}
