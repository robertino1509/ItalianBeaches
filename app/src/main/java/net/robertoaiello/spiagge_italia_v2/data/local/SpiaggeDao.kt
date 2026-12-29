package net.robertoaiello.spiagge_italia_v2.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpiaggeDao {

    @Query(
        """
        SELECT r.*, COUNT(b.id) AS beach_count,
               SUM(CASE WHEN b.is_visited = 1 THEN 1 ELSE 0 END) AS visited_count
        FROM regions r
        LEFT JOIN beaches b ON b.region_id = r.id
        GROUP BY r.id
        HAVING COUNT(b.id) > 0
        ORDER BY r.name ASC
        """,
    )
    fun observeRegionsWithCount(): Flow<List<RegionWithCount>>

    @Query("SELECT * FROM regions ORDER BY name ASC")
    fun observeAllRegions(): Flow<List<RegionEntity>>

    @Query("SELECT * FROM regions WHERE id = :regionId LIMIT 1")
    fun observeRegionById(regionId: Int): Flow<RegionEntity?>

    @Query("SELECT * FROM beaches WHERE region_id = :regionId ORDER BY name_it ASC")
    fun observeBeachesByRegion(regionId: Int): Flow<List<BeachEntity>>

    @Query("SELECT * FROM beaches ORDER BY name_it ASC")
    fun observeAllBeaches(): Flow<List<BeachEntity>>

    @Query("SELECT * FROM beaches WHERE is_favorite = 1 ORDER BY name_it ASC")
    fun observeFavoriteBeaches(): Flow<List<BeachEntity>>

    @Query("SELECT * FROM beaches WHERE id = :beachId LIMIT 1")
    fun observeBeachById(beachId: Int): Flow<BeachEntity?>

    @Query("SELECT * FROM beaches WHERE id = :beachId LIMIT 1")
    suspend fun getBeachById(beachId: Int): BeachEntity?

    @Query(
        """
        SELECT * FROM beaches
        WHERE name_it LIKE :pattern
           OR name_en LIKE :pattern
           OR province LIKE :pattern
           OR region_name LIKE :pattern
        ORDER BY name_it ASC
        LIMIT 100
        """,
    )
    fun searchBeaches(pattern: String): Flow<List<BeachEntity>>

    @Query("UPDATE beaches SET is_favorite = :isFavorite WHERE id = :beachId")
    suspend fun setFavorite(beachId: Int, isFavorite: Boolean)

    @Query("UPDATE beaches SET is_favorite = 1 WHERE id IN (:beachIds)")
    suspend fun markFavorites(beachIds: List<Int>)

    @Query("UPDATE beaches SET user_rating = :rating WHERE id = :beachId")
    suspend fun updateUserRating(beachId: Int, rating: Int)

    @Query("UPDATE beaches SET user_notes = :notes WHERE id = :beachId")
    suspend fun updateUserNotes(beachId: Int, notes: String)

    @Query(
        """
        SELECT * FROM beaches
        WHERE is_user_added = 0
          AND (is_favorite = 1 OR user_rating > 0 OR user_notes != '' OR local_photo_path != '' OR is_visited = 1 OR custom_cover_url != '' OR is_user_edited = 1)
        ORDER BY id ASC
        """,
    )
    suspend fun getUserCustomizedBeaches(): List<BeachEntity>

    @Query("UPDATE beaches SET is_favorite = :isFavorite, user_rating = :rating, user_notes = :notes, is_visited = :isVisited, custom_cover_url = :customCoverUrl, visited_at_epoch_ms = :visitedAtEpochMs WHERE id = :beachId")
    suspend fun restoreUserEntry(beachId: Int, isFavorite: Boolean, rating: Int, notes: String, isVisited: Boolean = false, customCoverUrl: String = "", visitedAtEpochMs: Long = 0L)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBeach(beach: BeachEntity)

    @Query("DELETE FROM beaches WHERE id = :beachId AND is_user_added = 1")
    suspend fun deleteUserBeach(beachId: Int)

    @Query("SELECT COALESCE(MAX(id), 0) FROM beaches")
    suspend fun getMaxBeachId(): Int

    @Query("SELECT * FROM beaches WHERE is_user_added = 1 ORDER BY id ASC")
    suspend fun getUserAddedBeaches(): List<BeachEntity>

    @Query("SELECT * FROM beaches WHERE is_user_added = 1 ORDER BY name_it ASC")
    fun observeUserAddedBeaches(): Flow<List<BeachEntity>>

    @Query("SELECT * FROM beaches WHERE is_user_added = 1 OR is_user_edited = 1 OR custom_cover_url != '' OR local_photo_path != '' ORDER BY name_it ASC")
    fun observePersonalBeaches(): Flow<List<BeachEntity>>

    @Query("UPDATE beaches SET latitude = :latitude, longitude = :longitude, is_user_edited = CASE WHEN is_user_added = 0 THEN 1 ELSE is_user_edited END WHERE id = :beachId")
    suspend fun updateCoordinates(beachId: Int, latitude: Double, longitude: Double)

    @Query("UPDATE beaches SET local_photo_path = :localPhotoPath WHERE id = :beachId")
    suspend fun updateLocalPhotoPath(beachId: Int, localPhotoPath: String)

    @Query("UPDATE beaches SET is_visited = :isVisited, visited_at_epoch_ms = :visitedAtEpochMs WHERE id = :beachId")
    suspend fun setVisited(beachId: Int, isVisited: Boolean, visitedAtEpochMs: Long = 0L)

    @Query("UPDATE beaches SET visited_at_epoch_ms = :visitedAtEpochMs WHERE id = :beachId")
    suspend fun updateVisitedAt(beachId: Int, visitedAtEpochMs: Long)

    @Query("SELECT * FROM beaches WHERE is_visited = 1 ORDER BY name_it ASC")
    fun observeVisitedBeaches(): Flow<List<BeachEntity>>

    @Query("UPDATE beaches SET custom_cover_url = :customCoverUrl WHERE id = :beachId")
    suspend fun updateCustomCoverUrl(beachId: Int, customCoverUrl: String)

    @Query("SELECT COUNT(*) FROM beaches WHERE is_visited = 1")
    fun observeVisitedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM beaches")
    fun observeTotalBeachCount(): Flow<Int>

    // Beach visits history
    @Query("SELECT * FROM beach_visits WHERE beach_id = :beachId ORDER BY visited_at_epoch_ms DESC, id DESC")
    fun observeVisitsForBeach(beachId: Int): Flow<List<BeachVisitEntity>>

    @Query("SELECT * FROM beach_visits WHERE beach_id = :beachId ORDER BY visited_at_epoch_ms DESC, id DESC")
    suspend fun getVisitsForBeach(beachId: Int): List<BeachVisitEntity>

    @Query("SELECT * FROM beach_visits ORDER BY beach_id ASC, visited_at_epoch_ms DESC, id DESC")
    suspend fun getAllVisits(): List<BeachVisitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisit(visit: BeachVisitEntity): Long

    @Query("DELETE FROM beach_visits WHERE id = :visitId")
    suspend fun deleteVisit(visitId: Long)

    @Query("DELETE FROM beach_visits WHERE beach_id = :beachId")
    suspend fun deleteVisitsForBeach(beachId: Int)

    // Trips & Trip stops
    @Query("SELECT * FROM trips ORDER BY start_date_epoch_ms DESC, created_at_epoch_ms DESC, id DESC")
    fun observeAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :tripId LIMIT 1")
    fun observeTripById(tripId: Long): Flow<TripEntity?>

    @Query("SELECT * FROM trip_stops ORDER BY stop_order ASC, id ASC")
    fun observeAllTripStops(): Flow<List<TripStopEntity>>

    @Query("SELECT * FROM trip_stops WHERE trip_id = :tripId ORDER BY stop_order ASC, id ASC")
    fun observeStopsForTrip(tripId: Long): Flow<List<TripStopEntity>>

    @Query("SELECT * FROM trips ORDER BY id ASC")
    suspend fun getAllTrips(): List<TripEntity>

    @Query("SELECT * FROM trip_stops ORDER BY trip_id ASC, stop_order ASC, id ASC")
    suspend fun getAllTripStops(): List<TripStopEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrip(trip: TripEntity): Long

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)

    @Query("DELETE FROM trip_stops WHERE trip_id = :tripId")
    suspend fun deleteStopsForTrip(tripId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTripStop(stop: TripStopEntity): Long

    @Query("UPDATE trip_stops SET note = :note WHERE id = :stopId")
    suspend fun updateTripStopNote(stopId: Long, note: String)

    @Query("DELETE FROM trip_stops WHERE id = :stopId")
    suspend fun deleteTripStop(stopId: Long)

    @Query("SELECT COALESCE(MAX(stop_order), 0) FROM trip_stops WHERE trip_id = :tripId")
    suspend fun getMaxStopOrder(tripId: Long): Int
}
