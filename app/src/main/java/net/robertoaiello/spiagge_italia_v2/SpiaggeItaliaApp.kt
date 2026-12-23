package net.robertoaiello.spiagge_italia_v2

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.local.LegacyFavoritesMigrator
import net.robertoaiello.spiagge_italia_v2.di.AppContainer
import org.maplibre.android.MapLibre

class SpiaggeItaliaApp : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        container = AppContainer(this)
        applicationScope.launch {
            LegacyFavoritesMigrator.migrateIfNeeded(
                context = this@SpiaggeItaliaApp,
                dao = container.database.spiaggeDao(),
            )
        }
    }
}
