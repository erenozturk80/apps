package com.example

import android.app.Application
import com.example.data.local.PreferencesRepository
import com.example.data.local.WeatherDatabase
import com.example.data.remote.MgmApiService
import com.example.data.repository.WeatherRepository
import com.example.widget.WidgetSupport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GokyuzuApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var weatherRepository: WeatherRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val moshi = MgmApiService.createMoshi()
        val api = MgmApiService.create(moshi)
        val db = WeatherDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        weatherRepository = WeatherRepository(api, db.weatherDao(), moshi)

        appScope.launch {
            weatherRepository.ensureDefaultCitiesSeeded()
            val prefs = preferencesRepository.getOnce()
            WidgetSupport.schedulePeriodicUpdates(this@GokyuzuApplication, prefs.refreshIntervalMinutes)
        }
    }
}
