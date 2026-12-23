package net.robertoaiello.spiagge_italia_v2.di

import android.content.Context
import net.robertoaiello.spiagge_italia_v2.data.local.SpiaggeDatabase
import net.robertoaiello.spiagge_italia_v2.data.location.LocationProvider
import net.robertoaiello.spiagge_italia_v2.data.remote.OpenMeteoClient
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository

class AppContainer(context: Context) {
    val database: SpiaggeDatabase = SpiaggeDatabase.build(context)
    val locationProvider: LocationProvider = LocationProvider(context.applicationContext)
    private val weatherClient: OpenMeteoClient = OpenMeteoClient()
    val repository: BeachRepository = BeachRepository(
        dao = database.spiaggeDao(),
        weatherClient = weatherClient,
        locationProvider = locationProvider,
    )
}
