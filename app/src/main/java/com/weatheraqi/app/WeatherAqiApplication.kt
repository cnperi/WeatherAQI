package com.weatheraqi.app

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import com.weatheraqi.app.data.local.AppPreferencesStore
import com.weatheraqi.app.data.local.weatherAqiDataStore
import com.weatheraqi.app.data.location.AndroidLocationProvider
import com.weatheraqi.app.data.location.LocationProvider
import com.weatheraqi.app.data.model.RefreshInterval
import com.weatheraqi.app.data.remote.OpenMeteoNetworkFactory
import com.weatheraqi.app.data.remote.OpenMeteoWeatherEnricher
import com.weatheraqi.app.data.remote.WaqiNetworkFactory
import com.weatheraqi.app.data.repository.WaqiRepository
import com.weatheraqi.app.widget.WeatherAqiMiniWidget
import com.weatheraqi.app.widget.WeatherAqiWidget
import com.weatheraqi.app.work.WidgetRefreshScheduler
import kotlinx.coroutines.flow.first

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val preferencesStore: AppPreferencesStore by lazy {
        AppPreferencesStore(appContext.weatherAqiDataStore)
    }

    val locationProvider: LocationProvider by lazy {
        AndroidLocationProvider(appContext)
    }

    val waqiRepository: WaqiRepository by lazy {
        WaqiRepository(
            api = WaqiNetworkFactory.createService(),
            tokenProvider = {
                val custom = preferencesStore.state.first().customWaqiToken.trim()
                if (isTokenConfigured(custom)) custom else BuildConfig.WAQI_TOKEN
            },
            weatherEnricher = OpenMeteoWeatherEnricher(OpenMeteoNetworkFactory.createService())
        )
    }

    suspend fun updateWidgets() {
        runCatching { WeatherAqiWidget().updateAll(appContext) }
        runCatching { WeatherAqiMiniWidget().updateAll(appContext) }
    }

    fun rescheduleRefreshIfNeeded(interval: RefreshInterval) {
        if (WidgetRefreshScheduler.hasActiveWidgets(appContext)) {
            WidgetRefreshScheduler.schedulePeriodic(
                context = appContext,
                intervalMinutes = interval.minutes,
                updateExisting = true
            )
        }
    }
}

class WeatherAqiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
