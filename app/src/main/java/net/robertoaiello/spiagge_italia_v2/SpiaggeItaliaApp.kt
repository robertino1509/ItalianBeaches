package net.robertoaiello.spiagge_italia_v2

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.data.local.LegacyFavoritesMigrator
import net.robertoaiello.spiagge_italia_v2.di.AppContainer
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre

class SpiaggeItaliaApp : Application(), ImageLoaderFactory {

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

    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "SpiaggeItaliaApp/5.0 (https://www.robertoaiello.net/)")
                    .build()
                chain.proceed(request)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .crossfade(true)
            .build()
    }
}
