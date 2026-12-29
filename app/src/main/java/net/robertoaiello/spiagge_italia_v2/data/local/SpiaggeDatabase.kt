package net.robertoaiello.spiagge_italia_v2.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RegionEntity::class,
        BeachEntity::class,
        BeachVisitEntity::class,
        TripEntity::class,
        TripStopEntity::class,
    ],
    version = 17,
    exportSchema = false,
)
abstract class SpiaggeDatabase : RoomDatabase() {
    abstract fun spiaggeDao(): SpiaggeDao

    companion object {
        private const val DB_NAME = "spiagge_v5.db"
        private const val ASSET_PATH = "database/spiagge.db"

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beaches ADD COLUMN user_rating INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE beaches ADD COLUMN user_notes TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beaches ADD COLUMN is_user_added INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE beaches ADD COLUMN local_photo_path TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beaches ADD COLUMN is_visited INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO regions (id, name, slug, image_asset, latitude, longitude, zoom) VALUES
                    (16, 'LOMBARDIA', 'lombardia', '', 45.65, 9.95, 8),
                    (17, 'PIEMONTE', 'piemonte', '', 45.05, 7.68, 8),
                    (18, 'TRENTINO ALTO ADIGE', 'trentino-alto-adige', '', 46.43, 11.35, 8),
                    (19, 'UMBRIA', 'umbria', '', 42.93, 12.62, 8),
                    (20, 'VALLE D''AOSTA', 'valle-daosta', '', 45.73, 7.32, 9)
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO beaches (id, region_id, name_it, name_en, description_it, description_en, latitude, longitude, region_name, province, type_it, type_en, crowding, management_it, management_en, services_it, services_en, thumbnail_asset, surface_it, surface_en, wiki_url_it, wiki_url_en) VALUES
                    (1286, 13, 'Laghetti di Marinello', 'Laghetti di Marinello', 'Celebre riserva naturale ai piedi del promontorio di Tindari: una lingua di sabbia dorata che cambia forma con le maree racchiudendo suggestivi laghetti salmastri di fronte alle Isole Eolie.', 'Famous nature reserve at the foot of the Tindari promontory, where a shifting spit of golden sand encloses scenic brackish lagoons facing the Aeolian Islands.', 38.1333, 15.0525, 'Sicilia', 'ME', 'Spiaggia', 'Beach', 'Alta', 'Libera', 'Free', 'Parcheggio nelle vicinanze, Sentieri naturalistici', 'Nearby parking, Nature trails', '', 'Sabbia', 'Sand', 'https://it.wikipedia.org/wiki/Riserva_naturale_orientata_Laghetti_di_Marinello', 'https://en.wikipedia.org/wiki/Laghetti_di_Marinello'),
                    (1287, 13, 'Spiaggia di Falcone', 'Falcone Beach', 'Ampio litorale tirrenico affacciato sul Golfo di Patti, con vista panoramica su Tindari e sulle Isole Eolie, ideale per famiglie e lunghe passeggiate al tramonto.', 'Wide Tyrrhenian coastline overlooking the Gulf of Patti, with panoramic views of Tindari and the Aeolian Islands, ideal for families and sunset walks.', 38.1195, 15.0835, 'Sicilia', 'ME', 'Spiaggia', 'Beach', 'Media', 'Attrezzata e libera', 'Serviced & Free', 'Parcheggio, Bar, Ristoranti, Noleggio attrezzature', 'Parking, Bars, Restaurants, Equipment rental', '', 'Sabbia e ghiaia', 'Sand and gravel', '', ''),
                    (1288, 13, 'Spiaggia di Mongiove', 'Mongiove Beach', 'Suggestiva baia nel comune di Patti caratterizzata da scogliere calcaree, faraglioni e grotte marine raggiungibili a nuoto o in pedalò, con acqua limpida e fondale digradante.', 'Scenic bay in Patti featuring limestone cliffs, sea stacks, and marine caves reachable by swimming or pedal boat, with clear water and gently sloping seabed.', 38.1489, 15.0169, 'Sicilia', 'ME', 'Spiaggia', 'Beach', 'Media', 'Attrezzata e libera', 'Serviced & Free', 'Parcheggio, Bar, Ristoranti, Noleggio pedalò e kayak', 'Parking, Bars, Restaurants, Pedal boat & kayak rental', '', 'Sabbia e ciottoli', 'Sand and pebbles', '', ''),
                    (1289, 13, 'Capo Calavà', 'Capo Calavà', 'Inconfondibile promontorio roccioso a picco sul Tirreno nel territorio di Gioiosa Marea, con calette riparate, acque cristalline ricche di fondali per snorkeling e vista diretta sulle Eolie.', 'Iconic rocky headland overlooking the Tyrrhenian Sea near Gioiosa Marea, offering sheltered coves, crystal-clear snorkeling waters, and direct views of the Aeolian Islands.', 38.1877, 14.9182, 'Sicilia', 'ME', 'Caletta', 'Cove', 'Alta', 'Attrezzata e libera', 'Serviced & Free', 'Parcheggio, Bar, Ristoranti, Noleggio attrezzature', 'Parking, Bars, Restaurants, Equipment rental', '', 'Sabbia e scogli', 'Sand and rocks', 'https://it.wikipedia.org/wiki/Capo_Calav%C3%A0', ''),
                    (1290, 13, 'Gliaca di Piraino', 'Gliaca di Piraino', 'Lunga spiaggia della Costa Saracena dominata dalla cinquecentesca Torre delle Ciaule, con lungomare attrezzato, acque trasparenti e splendidi tramonti verso le Eolie.', 'Long beach along the Saracen Coast overlooked by the 16th-century Torre delle Ciaule, featuring a lively seafront promenade, clear waters, and Aeolian sunset views.', 38.1725, 14.8492, 'Sicilia', 'ME', 'Spiaggia', 'Beach', 'Media', 'Attrezzata e libera', 'Serviced & Free', 'Parcheggio, Bar, Ristoranti, Docce, Noleggio attrezzature', 'Parking, Bars, Restaurants, Showers, Equipment rental', '', 'Sabbia e ciottoli', 'Sand and pebbles', '', ''),
                    (1291, 13, 'Spiaggia di Brolo', 'Brolo Beach', 'Litorale vivace e ben servito ai piedi del borgo medievale e del Castello di Brolo, di fronte al caratteristico Scoglio di Brolo circondato da acque azzurre.', 'Lively, well-serviced coastline at the foot of the medieval village and Castle of Brolo, facing the iconic Scoglio di Brolo surrounded by clear blue waters.', 38.1578, 14.8266, 'Sicilia', 'ME', 'Spiaggia', 'Beach', 'Media', 'Attrezzata e libera', 'Serviced & Free', 'Parcheggio, Bar, Ristoranti, Docce, Noleggio attrezzature', 'Parking, Bars, Restaurants, Showers, Equipment rental', '', 'Sabbia e ghiaia', 'Sand and gravel', 'https://it.wikipedia.org/wiki/Brolo', 'https://en.wikipedia.org/wiki/Brolo'),
                    (1292, 13, 'San Gregorio (Capo d''Orlando)', 'San Gregorio (Capo d''Orlando)', 'Pittoresco borgo marinaro alle porte di Capo d''Orlando: piccole baie di sabbia e ciottoli protette dagli scogli, acqua limpida e tramonti indimenticabili sulle Isole Eolie.', 'Picturesque fishing hamlet near Capo d''Orlando with small sand-and-pebble coves sheltered by rocks, clear water, and unforgettable sunsets over the Aeolian Islands.', 38.1618, 14.7634, 'Sicilia', 'ME', 'Caletta', 'Cove', 'Media', 'Attrezzata e libera', 'Serviced & Free', 'Parcheggio, Bar, Ristoranti, Noleggio attrezzature', 'Parking, Bars, Restaurants, Equipment rental', '', 'Sabbia e ciottoli', 'Sand and pebbles', '', '')
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val updates = listOf(
                    Triple(1286, "1286_s.jpg", "https://upload.wikimedia.org/wikipedia/commons/c/cf/Panorama_Laghetti_di_Marinello_e_Tindari.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=thumbnail_unscaled"),
                    Triple(1287, "1287_s.jpg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/61/Oliveri_from_Tindari.jpg/960px-Oliveri_from_Tindari.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=thumbnail"),
                    Triple(1288, "1288_s.jpg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/5/57/Mongiove_%28Patti%29_08_10_2023_02.jpg/960px-Mongiove_%28Patti%29_08_10_2023_02.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=thumbnail"),
                    Triple(1289, "1289_s.jpg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/a2/Capo_Calav%C3%A0.jpg/960px-Capo_Calav%C3%A0.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=thumbnail"),
                    Triple(1290, "1290_s.jpg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/7a/Piraino_-_Torre_delle_Ciavole_-_2023-09-01_08-08-11_001.JPG/960px-Piraino_-_Torre_delle_Ciavole_-_2023-09-01_08-08-11_001.JPG?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=thumbnail"),
                    Triple(1291, "1291_s.jpg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/8/8e/Brolo_pan.jpg/960px-Brolo_pan.jpg?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=thumbnail"),
                    Triple(1292, "1292_s.jpg", "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/6b/Capo_d%27Orlando_-_Vista_di_San_Gregorio_dal_Monte_della_Madonna.JPG/960px-Capo_d%27Orlando_-_Vista_di_San_Gregorio_dal_Monte_della_Madonna.JPG?utm_source=commons.wikimedia.org&utm_campaign=imageinfo&utm_content=thumbnail"),
                )
                for ((id, asset, url) in updates) {
                    db.execSQL(
                        "UPDATE beaches SET thumbnail_asset = ?, cover_image_url = ? WHERE id = ?",
                        arrayOf<Any>(asset, url, id),
                    )
                }
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE beaches SET thumbnail_asset = REPLACE(thumbnail_asset, '_s.jpg', '.jpg') WHERE thumbnail_asset LIKE '%_s.jpg'",
                )
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beaches ADD COLUMN custom_cover_url TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beaches ADD COLUMN visited_at_epoch_ms INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beaches ADD COLUMN is_user_edited INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS beach_visits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        beach_id INTEGER NOT NULL,
                        visited_at_epoch_ms INTEGER NOT NULL DEFAULT 0,
                        note TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_beach_visits_beach_id ON beach_visits (beach_id)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trips (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        start_date_epoch_ms INTEGER NOT NULL DEFAULT 0,
                        end_date_epoch_ms INTEGER NOT NULL DEFAULT 0,
                        notes TEXT NOT NULL DEFAULT '',
                        cover_photo_path TEXT NOT NULL DEFAULT '',
                        created_at_epoch_ms INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trip_stops (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        trip_id INTEGER NOT NULL,
                        beach_id INTEGER NOT NULL,
                        stop_order INTEGER NOT NULL DEFAULT 0,
                        visited_at_epoch_ms INTEGER NOT NULL DEFAULT 0,
                        note TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trip_stops_trip_id ON trip_stops (trip_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trip_stops_beach_id ON trip_stops (beach_id)")
                db.execSQL(
                    """
                    INSERT INTO beach_visits (beach_id, visited_at_epoch_ms, note)
                    SELECT id, visited_at_epoch_ms, '' FROM beaches WHERE is_visited = 1
                    """.trimIndent(),
                )
            }
        }

        fun build(context: Context): SpiaggeDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SpiaggeDatabase::class.java,
                DB_NAME,
            )
                .createFromAsset(ASSET_PATH)
                .addMigrations(MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17)
                .fallbackToDestructiveMigration()
                .build()
    }
}
