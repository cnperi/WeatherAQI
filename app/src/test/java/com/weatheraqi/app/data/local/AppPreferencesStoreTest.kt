package com.weatheraqi.app.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.AppLanguage
import com.weatheraqi.app.data.model.AppThemeMode
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.Attribution
import com.weatheraqi.app.data.model.DailyForecast
import com.weatheraqi.app.data.model.FavoriteStation
import com.weatheraqi.app.data.model.GeoCoordinates
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.data.model.PollutantMetrics
import com.weatheraqi.app.data.model.RefreshInterval
import com.weatheraqi.app.data.model.WeatherMetrics
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.data.model.WidgetVisualStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppPreferencesStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun persistsFavoritesSelectionAndCachedFeedAndResetsSelectionOnRemove() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.root, "test_prefs.preferences_pb") }
        )
        val store = AppPreferencesStore(dataStore)

        val initial = store.state.first()
        assertNull(initial.selectedStationId)
        assertTrue(initial.favorites.isEmpty())
        assertNull(initial.cachedFeed)

        store.addOrUpdateFavorite(FavoriteStation(stationId = 1451, name = "Shanghai", lastKnownAqi = 50))
        store.addOrUpdateFavorite(FavoriteStation(stationId = 1452, name = "Pudong", lastKnownAqi = null))
        store.addOrUpdateFavorite(FavoriteStation(stationId = 1451, name = "Shanghai (上海)", lastKnownAqi = 60))
        store.selectStation(1451)

        val afterAdd = store.state.first()
        assertEquals(1451, afterAdd.selectedStationId)
        assertEquals(2, afterAdd.favorites.size)
        assertEquals("Shanghai (上海)", afterAdd.favorites[0].name)
        assertEquals(60, afterAdd.favorites[0].lastKnownAqi)

        val sampleFeed = AirQualityFeed(
            stationId = 1451,
            stationName = "Shanghai (上海)",
            aqi = 88,
            dominantPollutant = "pm25",
            latitude = 31.2,
            longitude = 121.4,
            stationUrl = null,
            observedAt = "2026-12-24 17:00:00",
            timeZone = "+08:00",
            observedIso = null,
            pollutants = PollutantMetrics(pm25 = 88.0),
            weather = WeatherMetrics(temperatureC = 18.0),
            forecast = DailyForecast(),
            attributions = listOf(Attribution(name = "WAQI")),
            fetchedAtEpochMillis = 5000L
        )
        store.saveCachedFeed(sampleFeed)

        val afterCache = store.state.first()
        assertEquals(88, afterCache.cachedFeed?.aqi)
        assertEquals(88, afterCache.favorites.first { it.stationId == 1451 }.lastKnownAqi)
        assertEquals("2026-12-24 17:00:00", afterCache.favorites.first { it.stationId == 1451 }.lastUpdated)

        store.removeFavorite(1451)
        val afterRemove = store.state.first()
        assertNull(afterRemove.selectedStationId)
        assertEquals(listOf(1452), afterRemove.favorites.map { it.stationId })

        store.setAqiStandard(AqiStandard.CN_HJ633)
        store.saveLastLocation(GeoCoordinates(31.23, 121.47))
        store.setCustomWaqiToken("custom-test-token")
        val afterPrefs = store.state.first()
        assertEquals(AqiStandard.CN_HJ633, afterPrefs.aqiStandard)
        assertEquals(GeoCoordinates(31.23, 121.47), afterPrefs.lastLocation)
        assertEquals("custom-test-token", afterPrefs.customWaqiToken)

        store.setCustomWaqiToken("   ")
        assertEquals("", store.state.first().customWaqiToken)

        store.setWidgetCornerStyle(WidgetCornerStyle.SMALL)
        store.setAqiTextWeight(AqiTextWeight.BOLD)
        store.setAqiColorPalette(AqiColorPalette.SOFT_GRAY)
        store.setMeasurementUnit(MeasurementUnit.IMPERIAL)
        store.setRefreshInterval(RefreshInterval.MIN_30)
        store.setAppThemeMode(AppThemeMode.DARK)
        store.setAppLanguage(AppLanguage.EN)
        store.setWidgetVisualStyle(WidgetVisualStyle.CLASSIC_SOLID)
        store.setWidgetScrimDensity(WidgetScrimDensity.LIGHT)
        val afterStyle = store.state.first()
        assertEquals(WidgetCornerStyle.SMALL, afterStyle.widgetCornerStyle)
        assertEquals(AqiTextWeight.BOLD, afterStyle.aqiTextWeight)
        assertEquals(AqiColorPalette.SOFT_GRAY, afterStyle.aqiColorPalette)
        assertEquals(MeasurementUnit.IMPERIAL, afterStyle.measurementUnit)
        assertEquals(RefreshInterval.MIN_30, afterStyle.refreshInterval)
        assertEquals(AppThemeMode.DARK, afterStyle.appThemeMode)
        assertEquals(AppLanguage.EN, afterStyle.appLanguage)
        assertEquals(WidgetVisualStyle.CLASSIC_SOLID, afterStyle.widgetVisualStyle)
        assertEquals(WidgetScrimDensity.LIGHT, afterStyle.widgetScrimDensity)
    }

    @Test
    fun recoversGracefullyFromCorruptStoredJson() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.root, "corrupt_prefs.preferences_pb") }
        )
        dataStore.edit { prefs ->
            prefs[AppPreferencesStore.KEY_FAVORITES_JSON] = "{not-valid-json"
            prefs[AppPreferencesStore.KEY_CACHED_FEED_JSON] = "[also-invalid"
        }

        val store = AppPreferencesStore(dataStore)
        val state = store.state.first()
        assertTrue(state.favorites.isEmpty())
        assertNull(state.cachedFeed)
    }
}
