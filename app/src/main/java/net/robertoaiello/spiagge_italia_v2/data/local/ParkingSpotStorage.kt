package net.robertoaiello.spiagge_italia_v2.data.local

import android.content.Context

data class ParkingSpot(
    val latitude: Double,
    val longitude: Double,
    val savedAtEpochMs: Long,
    val note: String = "",
)

class ParkingSpotStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): ParkingSpot? {
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LON)) return null
        val lat = Double.fromBits(prefs.getLong(KEY_LAT, 0L))
        val lon = Double.fromBits(prefs.getLong(KEY_LON, 0L))
        val savedAt = prefs.getLong(KEY_SAVED_AT, 0L)
        val note = prefs.getString(KEY_NOTE, "").orEmpty()
        return ParkingSpot(latitude = lat, longitude = lon, savedAtEpochMs = savedAt, note = note)
    }

    fun save(spot: ParkingSpot) {
        prefs.edit()
            .putLong(KEY_LAT, spot.latitude.toRawBits())
            .putLong(KEY_LON, spot.longitude.toRawBits())
            .putLong(KEY_SAVED_AT, spot.savedAtEpochMs)
            .putString(KEY_NOTE, spot.note.trim())
            .apply()
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_LAT)
            .remove(KEY_LON)
            .remove(KEY_SAVED_AT)
            .remove(KEY_NOTE)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "spiagge_parking_spot"
        const val KEY_LAT = "lat_bits"
        const val KEY_LON = "lon_bits"
        const val KEY_SAVED_AT = "saved_at"
        const val KEY_NOTE = "note"
    }
}
