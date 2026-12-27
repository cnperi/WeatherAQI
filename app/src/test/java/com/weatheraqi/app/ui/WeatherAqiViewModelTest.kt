package com.weatheraqi.app.ui

import com.weatheraqi.app.data.local.PreferencesStorage
import com.weatheraqi.app.data.local.StoredAppState
import com.weatheraqi.app.data.location.LocationProvider
import com.weatheraqi.app.data.location.LocationResult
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherAqiViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun readFixture(name: String): String {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("waqi/$name")) {
            "Missing fixture: waqi/$name"
        }
        return stream.bufferedReader().use { it.readText() }
    }

    private fun jsonResponse(body: String): Response<ResponseBody> {
        return Response.success(body.toResponseBody("application/json".toMediaType()))
    }

    private class FakePreferencesStore(
        initial: StoredAppState = StoredAppState()
    ) : PreferencesStorage {
        private val backing = MutableStateFlow(initial)
        override val state: Flow<StoredAppState> = backing

        override suspend fun selectStation(stationId: Int?) {
            backing.update { it.copy(selectedStationId = stationId) }
        }

        override suspend fun addOrUpdateFavorite(station: FavoriteStation) {
            backing.update { current ->
                val list = current.favorites.toMutableList()
                val idx = list.indexOfFirst { it.stationId == station.stationId }
                if (idx >= 0) list[idx] = station else list.add(station)
                current.copy(favorites = list)
            }
        }

        override suspend fun removeFavorite(stationId: Int) {
            backing.update { current ->
                val nextSelected = if (current.selectedStationId == stationId) null else current.selectedStationId
                current.copy(
                    selectedStationId = nextSelected,
                    favorites = current.favorites.filterNot { it.stationId == stationId }
                )
            }
        }

        override suspend fun saveCachedFeed(feed: AirQualityFeed) {
            backing.update { current ->
                val refreshedFavs = current.favorites.map { fav ->
                    if (fav.stationId == feed.stationId) {
                        fav.copy(
                            name = feed.stationName,
                            lastKnownAqi = feed.aqi,
                            lastUpdated = feed.observedAt,
                            latitude = feed.latitude ?: fav.latitude,
                            longitude = feed.longitude ?: fav.longitude,
                            lastKnownPm25 = feed.pollutants.pm25 ?: fav.lastKnownPm25
                        )
                    } else {
                        fav
                    }
                }
                current.copy(cachedFeed = feed, favorites = refreshedFavs)
            }
        }

        override suspend fun updateFavoriteFromFeed(feed: AirQualityFeed) {
            backing.update { current ->
                val refreshedFavs = current.favorites.map { fav ->
                    if (fav.stationId == feed.stationId) {
                        fav.copy(
                            name = feed.stationName,
                            lastKnownAqi = feed.aqi,
                            lastUpdated = feed.observedAt,
                            latitude = feed.latitude ?: fav.latitude,
                            longitude = feed.longitude ?: fav.longitude,
                            lastKnownPm25 = feed.pollutants.pm25 ?: fav.lastKnownPm25
                        )
                    } else {
                        fav
                    }
                }
                current.copy(favorites = refreshedFavs)
            }
        }

        override suspend fun setAqiStandard(standard: AqiStandard) {
            backing.update { it.copy(aqiStandard = standard) }
        }

        override suspend fun saveLastLocation(coords: GeoCoordinates) {
            backing.update { it.copy(lastLocation = coords) }
        }

        override suspend fun setCustomWaqiToken(token: String) {
            backing.update { it.copy(customWaqiToken = token.trim()) }
        }

        override suspend fun setWidgetCornerStyle(style: WidgetCornerStyle) {
            backing.update { it.copy(widgetCornerStyle = style) }
        }

        override suspend fun setAqiTextWeight(weight: AqiTextWeight) {
            backing.update { it.copy(aqiTextWeight = weight) }
        }

        override suspend fun setAqiColorPalette(palette: AqiColorPalette) {
            backing.update { it.copy(aqiColorPalette = palette) }
        }

        override suspend fun setMeasurementUnit(unit: MeasurementUnit) {
            backing.update { it.copy(measurementUnit = unit) }
        }

        override suspend fun setRefreshInterval(interval: RefreshInterval) {
            backing.update { it.copy(refreshInterval = interval) }
        }

        override suspend fun setAppThemeMode(mode: AppThemeMode) {
            backing.update { it.copy(appThemeMode = mode) }
        }

        override suspend fun setAppLanguage(language: AppLanguage) {
            backing.update { it.copy(appLanguage = language) }
        }

        override suspend fun setWidgetVisualStyle(style: WidgetVisualStyle) {
            backing.update { it.copy(widgetVisualStyle = style) }
        }

        override suspend fun setWidgetScrimDensity(density: WidgetScrimDensity) {
            backing.update { it.copy(widgetScrimDensity = density) }
        }
    }

    private class FakeLocationProvider(
        var granted: Boolean = false,
        var nextResult: LocationResult = LocationResult.PermissionDenied
    ) : LocationProvider {
        override fun hasLocationPermission(): Boolean = granted
        override suspend fun getCurrentLocation(): LocationResult = nextResult
    }

    private class FakeWaqiApi(
        var hereHandler: () -> Response<ResponseBody>,
        var geoHandler: (Double, Double) -> Response<ResponseBody> = { _, _ -> hereHandler() },
        var stationHandler: (Int) -> Response<ResponseBody>,
        var searchHandler: (String) -> Response<ResponseBody>
    ) : WaqiApiService {
        var hereCalls = 0
        val geoCalls = mutableListOf<Pair<Double, Double>>()
        val stationCalls = mutableListOf<Int>()
        val searchCalls = mutableListOf<String>()

        override suspend fun getHereFeed(token: String): Response<ResponseBody> {
            hereCalls++
            return hereHandler()
        }

        override suspend fun getStationFeed(stationId: Int, token: String): Response<ResponseBody> {
            stationCalls.add(stationId)
            return stationHandler(stationId)
        }

        override suspend fun getGeoFeed(lat: Double, lng: Double, token: String): Response<ResponseBody> {
            geoCalls.add(lat to lng)
            return geoHandler(lat, lng)
        }

        override suspend fun searchStations(keyword: String, token: String): Response<ResponseBody> {
            searchCalls.add(keyword)
            return searchHandler(keyword)
        }
    }

    @Test
    fun usesDeviceLocationWhenPermittedAndCachesCoordinates() = runTest(testDispatcher) {
        val normalJson = readFixture("feed_normal.json")
        val api = FakeWaqiApi(
            hereHandler = { jsonResponse(normalJson) },
            stationHandler = { jsonResponse(normalJson) },
            searchHandler = { jsonResponse(readFixture("search_normal.json")) }
        )
        val location = FakeLocationProvider(
            granted = true,
            nextResult = LocationResult.Success(GeoCoordinates(31.23, 121.47))
        )
        val store = FakePreferencesStore()
        var widgetSyncCount = 0
        var rescheduledInterval: RefreshInterval? = null

        val vm = WeatherAqiViewModel(
            repository = WaqiRepository(api = api, tokenProvider = { "test-token" }),
            store = store,
            locationProvider = location,
            onWidgetSync = { widgetSyncCount++ },
            onRescheduleRefresh = { rescheduledInterval = it }
        )
        advanceUntilIdle()

        assertEquals(0, api.hereCalls)
        assertEquals(listOf(31.23 to 121.47), api.geoCalls)
        assertEquals(LocationSource.GPS_DEVICE, vm.uiState.value.locationSource)
        assertFalse(vm.uiState.value.needsLocationPermission)
        assertEquals(73, vm.uiState.value.displayFeed?.aqi)
        assertEquals(1, widgetSyncCount)

        // Switching to China standard recalculates immediately without extra API call and syncs widget
        vm.setAqiStandard(AqiStandard.CN_HJ633)
        advanceUntilIdle()
        assertEquals(AqiStandard.CN_HJ633, vm.uiState.value.aqiStandard)
        assertEquals(1, api.geoCalls.size)
        assertEquals(2, widgetSyncCount)
        assertTrue(vm.uiState.value.displayFeed!!.aqi!! < 73)

        vm.setWidgetCornerStyle(WidgetCornerStyle.SMALL)
        vm.setAqiTextWeight(AqiTextWeight.BOLD)
        vm.setAqiColorPalette(AqiColorPalette.UNIFORM_WHITE)
        vm.setMeasurementUnit(MeasurementUnit.IMPERIAL)
        vm.setRefreshInterval(RefreshInterval.MIN_15)
        vm.setAppThemeMode(AppThemeMode.DARK)
        vm.setAppLanguage(AppLanguage.EN)
        vm.setWidgetVisualStyle(WidgetVisualStyle.CLASSIC_SOLID)
        vm.setWidgetScrimDensity(WidgetScrimDensity.MEDIUM)
        advanceUntilIdle()
        assertEquals(WidgetCornerStyle.SMALL, vm.uiState.value.widgetCornerStyle)
        assertEquals(AqiTextWeight.BOLD, vm.uiState.value.aqiTextWeight)
        assertEquals(AqiColorPalette.UNIFORM_WHITE, vm.uiState.value.aqiColorPalette)
        assertEquals(MeasurementUnit.IMPERIAL, vm.uiState.value.measurementUnit)
        assertEquals(RefreshInterval.MIN_15, vm.uiState.value.refreshInterval)
        assertEquals(AppThemeMode.DARK, vm.uiState.value.appThemeMode)
        assertEquals(AppLanguage.EN, vm.uiState.value.appLanguage)
        assertEquals(WidgetVisualStyle.CLASSIC_SOLID, vm.uiState.value.widgetVisualStyle)
        assertEquals(WidgetScrimDensity.MEDIUM, vm.uiState.value.widgetScrimDensity)
        assertEquals(RefreshInterval.MIN_15, rescheduledInterval)
        assertEquals(10, widgetSyncCount)
    }

    @Test
    fun loadsInitialFeedCachesItAndKeepsCacheWhenSubsequentRefreshFails() = runTest(testDispatcher) {
        val normalJson = readFixture("feed_normal.json")
        var failNetwork = false
        val api = FakeWaqiApi(
            hereHandler = {
                if (failNetwork) throw IOException("offline") else jsonResponse(normalJson)
            },
            stationHandler = { jsonResponse(normalJson) },
            searchHandler = { jsonResponse(readFixture("search_normal.json")) }
        )
        val store = FakePreferencesStore()
        val vm = WeatherAqiViewModel(
            repository = WaqiRepository(api = api, tokenProvider = { "test-token" }),
            store = store,
            locationProvider = FakeLocationProvider()
        )

        advanceUntilIdle()
        assertEquals(1, api.hereCalls)
        assertEquals(LocationSource.IP_FALLBACK, vm.uiState.value.locationSource)
        assertEquals(73, vm.uiState.value.feed?.aqi)
        assertNull(vm.uiState.value.homeError)

        failNetwork = true
        vm.refreshHome()
        advanceUntilIdle()

        assertEquals(2, api.hereCalls)
        assertEquals(73, vm.uiState.value.feed?.aqi)
        assertNotNull(vm.uiState.value.homeError)
        assertTrue(vm.uiState.value.homeError!!.contains("网络连接失败"))
    }

    @Test
    fun searchFavoriteSelectAndRemoveFlowUpdatesStateAndSwitchesBackToCurrentLocation() = runTest(testDispatcher) {
        val normalJson = readFixture("feed_normal.json")
        val dashJson = readFixture("feed_dash_aqi.json")
        val searchJson = readFixture("search_normal.json")

        val api = FakeWaqiApi(
            hereHandler = { jsonResponse(normalJson) },
            stationHandler = { id ->
                if (id == 1452) jsonResponse(dashJson) else jsonResponse(normalJson)
            },
            searchHandler = { jsonResponse(searchJson) }
        )
        val store = FakePreferencesStore()
        val vm = WeatherAqiViewModel(
            repository = WaqiRepository(api = api, tokenProvider = { "test-token" }),
            store = store,
            locationProvider = FakeLocationProvider()
        )
        advanceUntilIdle()

        vm.selectTab(AppTab.FAVORITES)
        vm.onSearchQueryChange("Shanghai")
        vm.submitSearch()
        advanceUntilIdle()

        assertEquals(listOf("Shanghai"), api.searchCalls)
        assertEquals(2, vm.uiState.value.searchResults.size)

        val pudong = vm.uiState.value.searchResults[1]
        vm.toggleSearchItemFavorite(pudong)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.favoriteIds.contains(1452))

        vm.selectStationAndOpenHome(1452)
        advanceUntilIdle()
        assertEquals(AppTab.HOME, vm.uiState.value.selectedTab)
        assertEquals(1452, vm.uiState.value.selectedStationId)
        assertEquals(listOf(1452), api.stationCalls)
        assertEquals(9001, vm.uiState.value.feed?.stationId)

        vm.removeFavorite(1452)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.favoriteIds.contains(1452))
        assertNull(vm.uiState.value.selectedStationId)
        assertEquals(2, api.hereCalls)
    }

    @Test
    fun missingTokenShowsReadableErrorWithoutCrashingAndCustomTokenRecovers() = runTest(testDispatcher) {
        val normalJson = readFixture("feed_normal.json")
        val api = FakeWaqiApi(
            hereHandler = { jsonResponse(normalJson) },
            stationHandler = { jsonResponse(normalJson) },
            searchHandler = { jsonResponse(readFixture("search_normal.json")) }
        )
        val store = FakePreferencesStore()
        var customToken = ""
        val vm = WeatherAqiViewModel(
            repository = WaqiRepository(api = api, tokenProvider = { customToken }),
            store = store,
            locationProvider = FakeLocationProvider(),
            hasBuiltInToken = false
        )
        advanceUntilIdle()

        assertNull(vm.uiState.value.feed)
        assertNotNull(vm.uiState.value.homeError)
        assertTrue(vm.uiState.value.homeError!!.contains("未配置 WAQI Token"))
        assertEquals(0, api.hereCalls)

        customToken = "user-entered-token"
        vm.saveCustomToken("user-entered-token")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.hasCustomToken)
        assertEquals(1, api.hereCalls)
        assertEquals(73, vm.uiState.value.feed?.aqi)

        vm.clearCustomToken()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasCustomToken)
    }
}
