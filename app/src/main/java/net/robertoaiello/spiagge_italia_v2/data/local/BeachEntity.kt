package net.robertoaiello.spiagge_italia_v2.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "beaches",
    indices = [Index(value = ["region_id"], name = "index_beaches_region_id")],
)
data class BeachEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int,
    @ColumnInfo(name = "region_id")
    val regionId: Int,
    @ColumnInfo(name = "name_it")
    val nameIt: String,
    @ColumnInfo(name = "name_en")
    val nameEn: String,
    @ColumnInfo(name = "description_it")
    val descriptionIt: String,
    @ColumnInfo(name = "description_en")
    val descriptionEn: String,
    @ColumnInfo(name = "latitude")
    val latitude: Double,
    @ColumnInfo(name = "longitude")
    val longitude: Double,
    @ColumnInfo(name = "region_name")
    val regionName: String,
    @ColumnInfo(name = "province")
    val province: String,
    @ColumnInfo(name = "type_it")
    val typeIt: String,
    @ColumnInfo(name = "type_en")
    val typeEn: String,
    @ColumnInfo(name = "crowding")
    val crowding: String,
    @ColumnInfo(name = "management_it")
    val managementIt: String,
    @ColumnInfo(name = "management_en")
    val managementEn: String,
    @ColumnInfo(name = "services_it")
    val servicesIt: String,
    @ColumnInfo(name = "services_en")
    val servicesEn: String,
    @ColumnInfo(name = "thumbnail_asset")
    val thumbnailAsset: String,
    @ColumnInfo(name = "is_favorite", defaultValue = "0")
    val isFavorite: Boolean = false,
)
