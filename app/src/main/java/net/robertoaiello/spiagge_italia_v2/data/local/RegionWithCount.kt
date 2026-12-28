package net.robertoaiello.spiagge_italia_v2.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded

data class RegionWithCount(
    @Embedded val region: RegionEntity,
    @ColumnInfo(name = "beach_count") val beachCount: Int,
    @ColumnInfo(name = "visited_count") val visitedCount: Int = 0,
)
