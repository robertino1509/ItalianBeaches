package net.robertoaiello.spiagge_italia_v2.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "beach_visits",
    indices = [Index(value = ["beach_id"], name = "index_beach_visits_beach_id")],
)
data class BeachVisitEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "beach_id")
    val beachId: Int,
    @ColumnInfo(name = "visited_at_epoch_ms", defaultValue = "0")
    val visitedAtEpochMs: Long = 0L,
    @ColumnInfo(name = "note", defaultValue = "")
    val note: String = "",
)

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "start_date_epoch_ms", defaultValue = "0")
    val startDateEpochMs: Long = 0L,
    @ColumnInfo(name = "end_date_epoch_ms", defaultValue = "0")
    val endDateEpochMs: Long = 0L,
    @ColumnInfo(name = "notes", defaultValue = "")
    val notes: String = "",
    @ColumnInfo(name = "cover_photo_path", defaultValue = "")
    val coverPhotoPath: String = "",
    @ColumnInfo(name = "created_at_epoch_ms", defaultValue = "0")
    val createdAtEpochMs: Long = 0L,
)

@Entity(
    tableName = "trip_stops",
    indices = [
        Index(value = ["trip_id"], name = "index_trip_stops_trip_id"),
        Index(value = ["beach_id"], name = "index_trip_stops_beach_id"),
    ],
)
data class TripStopEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "trip_id")
    val tripId: Long,
    @ColumnInfo(name = "beach_id")
    val beachId: Int,
    @ColumnInfo(name = "stop_order", defaultValue = "0")
    val stopOrder: Int = 0,
    @ColumnInfo(name = "visited_at_epoch_ms", defaultValue = "0")
    val visitedAtEpochMs: Long = 0L,
    @ColumnInfo(name = "note", defaultValue = "")
    val note: String = "",
)
