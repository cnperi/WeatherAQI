package com.weatheraqi.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.weatheraqi.app.AppContainer
import com.weatheraqi.app.BuildConfig
import com.weatheraqi.app.isTokenConfigured
import com.weatheraqi.app.data.local.PreferencesStorage
import com.weatheraqi.app.data.location.LocationProvider
import com.weatheraqi.app.data.location.LocationResult
import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.AppLanguage
import com.weatheraqi.app.data.model.AppThemeMode
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiStandardConverter
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.FavoriteStation
import com.weatheraqi.app.data.model.GeoCoordinates
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.data.model.RefreshInterval
import com.weatheraqi.app.data.model.SearchStationItem
import com.weatheraqi.app.data.model.WaqiResult
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.data.model.WidgetVisualStyle
import com.weatheraqi.app.data.repository.WaqiRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("首页"),
    FAVORITES("收藏"),
    SETTINGS("设置")
}

enum class LocationSource(val label: String) {
    GPS_DEVICE("手机定位"),
    GPS_CACHED("手机定位（缓存坐标）"),
    IP_FALLBACK("IP 定位（未获取设备位置）"),
    STATION("指定站点")
}

data class WeatherAqiUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val selectedStationId: Int? = null,
    val favorites: List<FavoriteStation> = emptyList(),
    val feed: AirQualityFeed? = null,
    val aqiStandard: AqiStandard = AqiStandard.US_EPA,
    val widgetCornerStyle: WidgetCornerStyle = WidgetCornerStyle.LARGE,
    val aqiTextWeight: AqiTextWeight = AqiTextWeight.REGULAR,
    val aqiColorPalette: AqiColorPalette = AqiColorPalette.TONAL,
    val measurementUnit: MeasurementUnit = MeasurementUnit.METRIC,
    val refreshInterval: RefreshInterval = RefreshInterval.HOUR_1,
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val widgetVisualStyle: WidgetVisualStyle = WidgetVisualStyle.WEATHER_SCENIC,
    val widgetScrimDensity: WidgetScrimDensity = WidgetScrimDensity.DEEP,
    val isRefreshingFavorites: Boolean = false,
    val lastLocation: GeoCoordinates? = null,
    val hasCustomToken: Boolean = false,
    val hasBuiltInToken: Boolean = false,
    val tokenStatusNotice: String? = null,
    val locationSource: LocationSource = LocationSource.IP_FALLBACK,
    val needsLocationPermission: Boolean = false,
    val isLoadingHome: Boolean = false,
    val homeError: String? = null,
    val searchQuery: String = "",
    val searchResults: List<SearchStationItem> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val searchError: String? = null
) {
    val displayFeed: AirQualityFeed?
        get() = feed?.let { AqiStandardConverter.applyStandard(it, aqiStandard) }

    val favoriteIds: Set<Int>
        get() = favorites.map { it.stationId }.toSet()

    val isCurrentFeedFavorited: Boolean
        get() = feed != null && favoriteIds.contains(feed.stationId)
}

class WeatherAqiViewModel(
    private val repository: WaqiRepository,
    private val store: PreferencesStorage,
    private val locationProvider: LocationProvider,
    private val hasBuiltInToken: Boolean = isTokenConfigured(BuildConfig.WAQI_TOKEN),
    private val onWidgetSync: suspend () -> Unit = {},
    private val onRescheduleRefresh: (RefreshInterval) -> Unit = {}
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WeatherAqiUiState(
            hasBuiltInToken = hasBuiltInToken,
            needsLocationPermission = !locationProvider.hasLocationPermission()
        )
    )
    val uiState: StateFlow<WeatherAqiUiState> = _uiState.asStateFlow()

    private var hasInitialized = false
    private var lastLoadedStationId: Int? = null
    private var homeRefreshJob: Job? = null
    private var searchJob: Job? = null
    private var favoritesRefreshJob: Job? = null

    init {
        viewModelScope.launch {
            store.state.collect { stored ->
                val stationChanged = hasInitialized && stored.selectedStationId != lastLoadedStationId
                val cachedMatchesSelection = stored.cachedFeed != null && (
                    stored.selectedStationId == null ||
                        stored.cachedFeed.stationId == stored.selectedStationId
                    )

                _uiState.update { current ->
                    val nextFeed = when {
                        stationChanged -> stored.cachedFeed.takeIf { cachedMatchesSelection }
                        current.feed == null && cachedMatchesSelection -> stored.cachedFeed
                        else -> current.feed
                    }
                    current.copy(
                        selectedStationId = stored.selectedStationId,
                        favorites = stored.favorites,
                        feed = nextFeed,
                        aqiStandard = stored.aqiStandard,
                        widgetCornerStyle = stored.widgetCornerStyle,
                        aqiTextWeight = stored.aqiTextWeight,
                        aqiColorPalette = stored.aqiColorPalette,
                        measurementUnit = stored.measurementUnit,
                        refreshInterval = stored.refreshInterval,
                        appThemeMode = stored.appThemeMode,
                        appLanguage = stored.appLanguage,
                        widgetVisualStyle = stored.widgetVisualStyle,
                        widgetScrimDensity = stored.widgetScrimDensity,
                        lastLocation = stored.lastLocation,
                        hasCustomToken = isTokenConfigured(stored.customWaqiToken)
                    )
                }

                if (!hasInitialized || stationChanged) {
                    hasInitialized = true
                    lastLoadedStationId = stored.selectedStationId
                    refreshHomeInternal(stored.selectedStationId, stored.lastLocation)
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setAqiStandard(standard: AqiStandard) {
        if (_uiState.value.aqiStandard == standard) return
        _uiState.update { it.copy(aqiStandard = standard) }
        viewModelScope.launch {
            store.setAqiStandard(standard)
            onWidgetSync()
        }
    }

    fun setWidgetCornerStyle(style: WidgetCornerStyle) {
        if (_uiState.value.widgetCornerStyle == style) return
        _uiState.update { it.copy(widgetCornerStyle = style) }
        viewModelScope.launch {
            store.setWidgetCornerStyle(style)
            onWidgetSync()
        }
    }

    fun setAqiTextWeight(weight: AqiTextWeight) {
        if (_uiState.value.aqiTextWeight == weight) return
        _uiState.update { it.copy(aqiTextWeight = weight) }
        viewModelScope.launch {
            store.setAqiTextWeight(weight)
            onWidgetSync()
        }
    }

    fun setAqiColorPalette(palette: AqiColorPalette) {
        if (_uiState.value.aqiColorPalette == palette) return
        _uiState.update { it.copy(aqiColorPalette = palette) }
        viewModelScope.launch {
            store.setAqiColorPalette(palette)
            onWidgetSync()
        }
    }

    fun setMeasurementUnit(unit: MeasurementUnit) {
        if (_uiState.value.measurementUnit == unit) return
        _uiState.update { it.copy(measurementUnit = unit) }
        viewModelScope.launch {
            store.setMeasurementUnit(unit)
            onWidgetSync()
        }
    }

    fun setRefreshInterval(interval: RefreshInterval) {
        if (_uiState.value.refreshInterval == interval) return
        _uiState.update { it.copy(refreshInterval = interval) }
        viewModelScope.launch {
            store.setRefreshInterval(interval)
            onRescheduleRefresh(interval)
        }
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        if (_uiState.value.appThemeMode == mode) return
        _uiState.update { it.copy(appThemeMode = mode) }
        viewModelScope.launch {
            store.setAppThemeMode(mode)
            onWidgetSync()
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        if (_uiState.value.appLanguage == language) return
        _uiState.update { it.copy(appLanguage = language) }
        viewModelScope.launch {
            store.setAppLanguage(language)
            onWidgetSync()
        }
    }

    fun setWidgetVisualStyle(style: WidgetVisualStyle) {
        if (_uiState.value.widgetVisualStyle == style) return
        _uiState.update { it.copy(widgetVisualStyle = style) }
        viewModelScope.launch {
            store.setWidgetVisualStyle(style)
            onWidgetSync()
        }
    }

    fun setWidgetScrimDensity(density: WidgetScrimDensity) {
        if (_uiState.value.widgetScrimDensity == density) return
        _uiState.update { it.copy(widgetScrimDensity = density) }
        viewModelScope.launch {
            store.setWidgetScrimDensity(density)
            onWidgetSync()
        }
    }

    fun refreshAllFavorites() {
        val currentFavorites = _uiState.value.favorites
        if (currentFavorites.isEmpty()) return
        favoritesRefreshJob?.cancel()
        favoritesRefreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingFavorites = true) }
            try {
                for (fav in currentFavorites) {
                    val res = repository.fetchStationFeed(fav.stationId)
                    if (res is WaqiResult.Success) {
                        store.updateFavoriteFromFeed(res.data)
                    }
                }
            } finally {
                _uiState.update { it.copy(isRefreshingFavorites = false) }
            }
        }
    }

    fun saveCustomToken(rawToken: String) {
        val trimmed = rawToken.trim()
        if (!isTokenConfigured(trimmed)) {
            _uiState.update { it.copy(tokenStatusNotice = "请输入有效的 WAQI Token") }
            return
        }
        viewModelScope.launch {
            store.setCustomWaqiToken(trimmed)
            _uiState.update {
                it.copy(
                    hasCustomToken = true,
                    tokenStatusNotice = "自定义 Token 已保存，正在刷新数据"
                )
            }
            refreshHome()
        }
    }

    fun clearCustomToken() {
        viewModelScope.launch {
            store.setCustomWaqiToken("")
            _uiState.update {
                it.copy(
                    hasCustomToken = false,
                    tokenStatusNotice = if (hasBuiltInToken) {
                        "已清除自定义 Token，恢复使用构建内置 Token"
                    } else {
                        "已清除自定义 Token"
                    }
                )
            }
            refreshHome()
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(needsLocationPermission = !granted) }
        if (granted && _uiState.value.selectedStationId == null) {
            refreshHome()
        }
    }

    fun refreshHome() {
        val state = _uiState.value
        refreshHomeInternal(state.selectedStationId, state.lastLocation)
    }

    fun selectStationAndOpenHome(stationId: Int?) {
        _uiState.update { it.copy(selectedTab = AppTab.HOME, homeError = null) }
        val sameStation = hasInitialized && _uiState.value.selectedStationId == stationId
        viewModelScope.launch {
            store.selectStation(stationId)
            if (sameStation) {
                refreshHomeInternal(stationId, _uiState.value.lastLocation)
            }
        }
    }

    fun toggleCurrentFeedFavorite() {
        val currentFeed = _uiState.value.feed ?: return
        viewModelScope.launch {
            if (_uiState.value.favoriteIds.contains(currentFeed.stationId)) {
                store.removeFavorite(currentFeed.stationId)
            } else {
                store.addOrUpdateFavorite(
                    FavoriteStation(
                        stationId = currentFeed.stationId,
                        name = currentFeed.stationName,
                        lastKnownAqi = currentFeed.aqi,
                        lastUpdated = currentFeed.observedAt,
                        latitude = currentFeed.latitude,
                        longitude = currentFeed.longitude,
                        lastKnownPm25 = currentFeed.pollutants.pm25
                    )
                )
            }
        }
    }

    fun toggleSearchItemFavorite(item: SearchStationItem) {
        viewModelScope.launch {
            if (_uiState.value.favoriteIds.contains(item.uid)) {
                store.removeFavorite(item.uid)
            } else {
                store.addOrUpdateFavorite(
                    FavoriteStation(
                        stationId = item.uid,
                        name = item.name,
                        lastKnownAqi = item.aqi,
                        lastUpdated = item.observedAt,
                        latitude = item.latitude,
                        longitude = item.longitude
                    )
                )
            }
        }
    }

    fun removeFavorite(stationId: Int) {
        viewModelScope.launch {
            store.removeFavorite(stationId)
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
    }

    fun clearSearchQuery() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchResults = emptyList(),
                isSearching = false,
                hasSearched = false,
                searchError = null
            )
        }
    }

    fun submitSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isEmpty()) {
            _uiState.update {
                it.copy(
                    searchResults = emptyList(),
                    isSearching = false,
                    hasSearched = false,
                    searchError = "请输入城市或监测站名称"
                )
            }
            return
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            when (val result = repository.searchStations(query)) {
                is WaqiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            searchResults = result.data,
                            isSearching = false,
                            hasSearched = true,
                            searchError = null
                        )
                    }
                }

                is WaqiResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            hasSearched = true,
                            searchError = result.error.userMessage
                        )
                    }
                }
            }
        }
    }

    private fun refreshHomeInternal(stationId: Int?, cachedCoords: GeoCoordinates?) {
        homeRefreshJob?.cancel()
        homeRefreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHome = true, homeError = null) }

            val result = if (stationId != null) {
                _uiState.update { it.copy(locationSource = LocationSource.STATION) }
                repository.fetchStationFeed(stationId)
            } else {
                fetchCurrentLocationWithFallback(cachedCoords)
            }

            when (result) {
                is WaqiResult.Success -> {
                    store.saveCachedFeed(result.data)
                    onWidgetSync()
                    _uiState.update {
                        it.copy(
                            feed = result.data,
                            isLoadingHome = false,
                            homeError = null
                        )
                    }
                }

                is WaqiResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingHome = false,
                            homeError = result.error.userMessage
                        )
                    }
                }
            }
        }
    }

    private suspend fun fetchCurrentLocationWithFallback(
        cachedCoords: GeoCoordinates?
    ): WaqiResult<AirQualityFeed> {
        return when (val loc = locationProvider.getCurrentLocation()) {
            is LocationResult.Success -> {
                store.saveLastLocation(loc.coords)
                _uiState.update {
                    it.copy(
                        needsLocationPermission = false,
                        locationSource = LocationSource.GPS_DEVICE,
                        lastLocation = loc.coords
                    )
                }
                repository.fetchGeoFeed(loc.coords.latitude, loc.coords.longitude)
            }

            LocationResult.PermissionDenied -> {
                _uiState.update { it.copy(needsLocationPermission = true) }
                if (cachedCoords != null) {
                    _uiState.update { it.copy(locationSource = LocationSource.GPS_CACHED) }
                    repository.fetchGeoFeed(cachedCoords.latitude, cachedCoords.longitude)
                } else {
                    _uiState.update { it.copy(locationSource = LocationSource.IP_FALLBACK) }
                    repository.fetchCurrentLocationFeed()
                }
            }

            LocationResult.Unavailable -> {
                _uiState.update {
                    it.copy(needsLocationPermission = !locationProvider.hasLocationPermission())
                }
                if (cachedCoords != null) {
                    _uiState.update { it.copy(locationSource = LocationSource.GPS_CACHED) }
                    repository.fetchGeoFeed(cachedCoords.latitude, cachedCoords.longitude)
                } else {
                    _uiState.update { it.copy(locationSource = LocationSource.IP_FALLBACK) }
                    repository.fetchCurrentLocationFeed()
                }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WeatherAqiViewModel(
                        repository = container.waqiRepository,
                        store = container.preferencesStore,
                        locationProvider = container.locationProvider,
                        onWidgetSync = { container.updateWidgets() },
                        onRescheduleRefresh = { container.rescheduleRefreshIfNeeded(it) }
                    ) as T
                }
            }
    }
}
