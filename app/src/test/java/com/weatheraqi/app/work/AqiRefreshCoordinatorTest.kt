package com.weatheraqi.app.work

import com.weatheraqi.app.data.local.PreferencesStorage
import com.weatheraqi.app.data.local.StoredAppState
import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.AppLanguage
import com.weatheraqi.app.data.model.AppThemeMode
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.FavoriteStation
import com.weatheraqi.app.data.model.GeoCoordinates
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.data.model.RefreshInterval
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.data.model.WidgetVisualStyle
import com.weatheraqi.app.data.remote.WaqiApiService
import com.weatheraqi.app.data.repository.WaqiRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class AqiRefreshCoordinatorTest {

    private fun readFixture(name: String): String {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("waqi/$name")) {
            "Missing fixture: waqi/$name"
        }
        return stream.bufferedReader().use { it.readText() }
    }

    private fun jsonResponse(body: String): Response<ResponseBody> {
        return Response.success(body.toResponseBody("application/json".toMediaType()))
    }

    private class MemoryStore(initial: StoredAppState = StoredAppState()) : PreferencesStorage {
        private val flow = MutableStateFlow(initial)
        override val state: Flow<StoredAppState> = flow
        override suspend fun selectStation(stationId: Int?) {
            flow.update { it.copy(selectedStationId = stationId) }
        }
        override suspend fun addOrUpdateFavorite(station: FavoriteStation) = Unit
        override suspend fun removeFavorite(stationId: Int) = Unit
        override suspend fun saveCachedFeed(feed: AirQualityFeed) {
            flow.update { it.copy(cachedFeed = feed) }
        }
        override suspend fun updateFavoriteFromFeed(feed: AirQualityFeed) = Unit
        override suspend fun setAqiStandard(standard: AqiStandard) {
            flow.update { it.copy(aqiStandard = standard) }
        }
        override suspend fun saveLastLocation(coords: GeoCoordinates) {
            flow.update { it.copy(lastLocation = coords) }
        }
        override suspend fun setCustomWaqiToken(token: String) {
            flow.update { it.copy(customWaqiToken = token.trim()) }
        }
        override suspend fun setWidgetCornerStyle(style: WidgetCornerStyle) {
            flow.update { it.copy(widgetCornerStyle = style) }
        }
        override suspend fun setAqiTextWeight(weight: AqiTextWeight) {
            flow.update { it.copy(aqiTextWeight = weight) }
        }
        override suspend fun setAqiColorPalette(palette: AqiColorPalette) {
            flow.update { it.copy(aqiColorPalette = palette) }
        }
        override suspend fun setMeasurementUnit(unit: MeasurementUnit) {
            flow.update { it.copy(measurementUnit = unit) }
        }
        override suspend fun setRefreshInterval(interval: RefreshInterval) {
            flow.update { it.copy(refreshInterval = interval) }
        }
        override suspend fun setAppThemeMode(mode: AppThemeMode) {
            flow.update { it.copy(appThemeMode = mode) }
        }
        override suspend fun setAppLanguage(language: AppLanguage) {
            flow.update { it.copy(appLanguage = language) }
        }
        override suspend fun setWidgetVisualStyle(style: WidgetVisualStyle) {
            flow.update { it.copy(widgetVisualStyle = style) }
        }
        override suspend fun setWidgetScrimDensity(density: WidgetScrimDensity) {
            flow.update { it.copy(widgetScrimDensity = density) }
        }
    }

    private class StubApi(
        private val here: () -> Response<ResponseBody> = { error("unexpected here") },
        private val geo: (Double, Double) -> Response<ResponseBody> = { _, _ -> error("unexpected geo") },
        private val station: (Int) -> Response<ResponseBody> = { error("unexpected station") }
    ) : WaqiApiService {
        var calledStationId: Int? = null
        var calledGeo: Pair<Double, Double>? = null
        override suspend fun getHereFeed(token: String) = here()
        override suspend fun getStationFeed(stationId: Int, token: String): Response<ResponseBody> {
            calledStationId = stationId
            return station(stationId)
        }
        override suspend fun getGeoFeed(lat: Double, lng: Double, token: String): Response<ResponseBody> {
            calledGeo = lat to lng
            return geo(lat, lng)
        }
        override suspend fun searchStations(keyword: String, token: String) = error("unused")
    }

    @Test
    fun refreshesSelectedStationAndPersistsCache() = runTest {
        val store = MemoryStore(StoredAppState(selectedStationId = 1451))
        val api = StubApi(station = { jsonResponse(readFixture("feed_normal.json")) })
        val repo = WaqiRepository(api = api, tokenProvider = { "test-token" })

        val outcome = AqiRefreshCoordinator.refreshSelectedStation(repo, store)
        assertEquals(RefreshOutcome.SUCCESS, outcome)
        assertEquals(1451, api.calledStationId)
        assertEquals(73, store.state.first().cachedFeed?.aqi)
    }

    @Test
    fun refreshesUsingCachedGeoCoordinatesWhenSelectedStationIsNull() = runTest {
        val store = MemoryStore(
            StoredAppState(
                selectedStationId = null,
                lastLocation = GeoCoordinates(31.23, 121.47)
            )
        )
        val api = StubApi(geo = { _, _ -> jsonResponse(readFixture("feed_normal.json")) })
        val repo = WaqiRepository(api = api, tokenProvider = { "test-token" })

        val outcome = AqiRefreshCoordinator.refreshSelectedStation(repo, store)
        assertEquals(RefreshOutcome.SUCCESS, outcome)
        assertEquals(31.23 to 121.47, api.calledGeo)
        assertEquals(73, store.state.first().cachedFeed?.aqi)
    }

    @Test
    fun retriesOnTransientNetworkOrQuotaErrors() = runTest {
        val store = MemoryStore()

        val offlineRepo = WaqiRepository(
            api = StubApi(here = { throw IOException("timeout") }),
            tokenProvider = { "test-token" }
        )
        assertEquals(
            RefreshOutcome.RETRY,
            AqiRefreshCoordinator.refreshSelectedStation(offlineRepo, store)
        )

        val quotaRepo = WaqiRepository(
            api = StubApi(here = { jsonResponse(readFixture("error_over_quota.json")) }),
            tokenProvider = { "test-token" }
        )
        assertEquals(
            RefreshOutcome.RETRY,
            AqiRefreshCoordinator.refreshSelectedStation(quotaRepo, store)
        )
    }

    @Test
    fun failsImmediatelyOnMissingOrInvalidToken() = runTest {
        val store = MemoryStore()

        val missingRepo = WaqiRepository(api = StubApi(), tokenProvider = { "" })
        assertEquals(
            RefreshOutcome.FAILURE,
            AqiRefreshCoordinator.refreshSelectedStation(missingRepo, store)
        )

        val invalidRepo = WaqiRepository(
            api = StubApi(here = { jsonResponse(readFixture("error_invalid_key.json")) }),
            tokenProvider = { "bad-token" }
        )
        assertEquals(
            RefreshOutcome.FAILURE,
            AqiRefreshCoordinator.refreshSelectedStation(invalidRepo, store)
        )
    }
}
