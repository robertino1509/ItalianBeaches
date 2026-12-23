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
        SELECT r.*, COUNT(b.id) AS beach_count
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
          AND (is_favorite = 1 OR user_rating > 0 OR user_notes != '' OR local_photo_path != '' OR is_visited = 1)
        ORDER BY id ASC
        """,
    )
    suspend fun getUserCustomizedBeaches(): List<BeachEntity>

    @Query("UPDATE beaches SET is_favorite = :isFavorite, user_rating = :rating, user_notes = :notes, is_visited = :isVisited WHERE id = :beachId")
    suspend fun restoreUserEntry(beachId: Int, isFavorite: Boolean, rating: Int, notes: String, isVisited: Boolean = false)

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

    @Query("UPDATE beaches SET local_photo_path = :localPhotoPath WHERE id = :beachId")
    suspend fun updateLocalPhotoPath(beachId: Int, localPhotoPath: String)

    @Query("UPDATE beaches SET is_visited = :isVisited WHERE id = :beachId")
    suspend fun setVisited(beachId: Int, isVisited: Boolean)

    @Query("SELECT COUNT(*) FROM beaches WHERE is_visited = 1")
    fun observeVisitedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM beaches")
    fun observeTotalBeachCount(): Flow<Int>
}
