package net.robertoaiello.spiagge_italia_v2.data.local

import androidx.room.Dao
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
        ORDER BY r.name ASC
        """,
    )
    fun observeRegionsWithCount(): Flow<List<RegionWithCount>>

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
}
