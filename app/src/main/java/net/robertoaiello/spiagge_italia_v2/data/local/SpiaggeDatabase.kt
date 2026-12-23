package net.robertoaiello.spiagge_italia_v2.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RegionEntity::class, BeachEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SpiaggeDatabase : RoomDatabase() {
    abstract fun spiaggeDao(): SpiaggeDao

    companion object {
        private const val DB_NAME = "spiagge_v5.db"
        private const val ASSET_PATH = "database/spiagge.db"

        fun build(context: Context): SpiaggeDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SpiaggeDatabase::class.java,
                DB_NAME,
            )
                .createFromAsset(ASSET_PATH)
                .build()
    }
}
