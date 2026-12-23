package net.robertoaiello.spiagge_italia_v2.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One-time migration of legacy SharedPreferences favorite beach IDs (v4.x)
 * into the Room database without scanning 0..10,000 keys.
 */
object LegacyFavoritesMigrator {
    private const val LEGACY_PREFS_NAME = "net.robertoaiello.spiagge_italia_v2"
    private const val APP_PREFS_NAME = "spiagge_italia_prefs_v5"
    private const val KEY_MIGRATED = "legacy_favorites_migrated_v5"

    suspend fun migrateIfNeeded(context: Context, dao: SpiaggeDao) {
        withContext(Dispatchers.IO) {
            val appPrefs = context.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)
            if (appPrefs.getBoolean(KEY_MIGRATED, false)) return@withContext

            val legacyPrefs = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            val favoriteIds = legacyPrefs.all.keys
                .mapNotNull { key -> key.toIntOrNull() }
                .distinct()

            if (favoriteIds.isNotEmpty()) {
                // Chunk to stay well under SQLite's 999 bind parameter limit.
                favoriteIds.chunked(500).forEach { chunk ->
                    dao.markFavorites(chunk)
                }
            }

            appPrefs.edit().putBoolean(KEY_MIGRATED, true).apply()
        }
    }
}
