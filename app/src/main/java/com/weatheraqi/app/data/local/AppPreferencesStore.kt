package com.weatheraqi.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import com.weatheraqi.app.data.remote.WaqiParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

val Context.weatherAqiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "weather_aqi_prefs"
)

data class StoredAppState(
    val selectedStationId: Int? = null,
    val favorites: List<FavoriteStation> = emptyList(),
    val cachedFeed: AirQualityFeed? = null,
    val aqiStandard: AqiStandard = AqiStandard.US_EPA,
    val lastLocation: GeoCoordinates? = null,
    val customWaqiToken: String = "",
    val widgetCornerStyle: WidgetCornerStyle = WidgetCornerStyle.LARGE,
    val aqiTextWeight: AqiTextWeight = AqiTextWeight.REGULAR,
    val aqiColorPalette: AqiColorPalette = AqiColorPalette.TONAL,
    val measurementUnit: MeasurementUnit = MeasurementUnit.METRIC,
    val refreshInterval: RefreshInterval = RefreshInterval.HOUR_1,
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val widgetVisualStyle: WidgetVisualStyle = WidgetVisualStyle.WEATHER_SCENIC,
    val widgetScrimDensity: WidgetScrimDensity = WidgetScrimDensity.DEEP
)

interface PreferencesStorage {
    val state: Flow<StoredAppState>
    suspend fun selectStation(stationId: Int?)
    suspend fun addOrUpdateFavorite(station: FavoriteStation)
    suspend fun removeFavorite(stationId: Int)
    suspend fun saveCachedFeed(feed: AirQualityFeed)
    suspend fun updateFavoriteFromFeed(feed: AirQualityFeed)
    suspend fun setAqiStandard(standard: AqiStandard)
    suspend fun saveLastLocation(coords: GeoCoordinates)
    suspend fun setCustomWaqiToken(token: String)
    suspend fun setWidgetCornerStyle(style: WidgetCornerStyle)
    suspend fun setAqiTextWeight(weight: AqiTextWeight)
    suspend fun setAqiColorPalette(palette: AqiColorPalette)
    suspend fun setMeasurementUnit(unit: MeasurementUnit)
    suspend fun setRefreshInterval(interval: RefreshInterval)
    suspend fun setAppThemeMode(mode: AppThemeMode)
    suspend fun setAppLanguage(language: AppLanguage)
    suspend fun setWidgetVisualStyle(style: WidgetVisualStyle)
    suspend fun setWidgetScrimDensity(density: WidgetScrimDensity)
}

class AppPreferencesStore(
    private val dataStore: DataStore<Preferences>,
    private val json: Json = WaqiParser.defaultJson()
) : PreferencesStorage {
    override val state: Flow<StoredAppState> = dataStore.data.map { prefs ->
        StoredAppState(
            selectedStationId = prefs[KEY_SELECTED_STATION_ID],
            favorites = decodeFavorites(prefs[KEY_FAVORITES_JSON]),
            cachedFeed = decodeCachedFeed(prefs[KEY_CACHED_FEED_JSON]),
            aqiStandard = AqiStandard.fromCode(prefs[KEY_AQI_STANDARD]),
            lastLocation = decodeLocation(prefs[KEY_LAST_LOCATION_JSON]),
            customWaqiToken = prefs[KEY_CUSTOM_WAQI_TOKEN].orEmpty(),
            widgetCornerStyle = WidgetCornerStyle.fromCode(prefs[KEY_WIDGET_CORNER_STYLE]),
            aqiTextWeight = AqiTextWeight.fromCode(prefs[KEY_AQI_TEXT_WEIGHT]),
            aqiColorPalette = AqiColorPalette.fromCode(prefs[KEY_AQI_COLOR_PALETTE]),
            measurementUnit = MeasurementUnit.fromCode(prefs[KEY_MEASUREMENT_UNIT]),
            refreshInterval = RefreshInterval.fromMinutes(prefs[KEY_REFRESH_INTERVAL_MINUTES]),
            appThemeMode = AppThemeMode.fromCode(prefs[KEY_APP_THEME_MODE]),
            appLanguage = AppLanguage.fromCode(prefs[KEY_APP_LANGUAGE]),
            widgetVisualStyle = WidgetVisualStyle.fromCode(prefs[KEY_WIDGET_VISUAL_STYLE]),
            widgetScrimDensity = WidgetScrimDensity.fromCode(prefs[KEY_WIDGET_SCRIM_DENSITY])
        )
    }

    override suspend fun selectStation(stationId: Int?) {
        dataStore.edit { prefs ->
            if (stationId == null) {
                prefs.remove(KEY_SELECTED_STATION_ID)
            } else {
                prefs[KEY_SELECTED_STATION_ID] = stationId
            }
        }
    }

    override suspend fun addOrUpdateFavorite(station: FavoriteStation) {
        dataStore.edit { prefs ->
            val current = decodeFavorites(prefs[KEY_FAVORITES_JSON]).toMutableList()
            val index = current.indexOfFirst { it.stationId == station.stationId }
            if (index >= 0) {
                current[index] = station
            } else {
                current.add(station)
            }
            prefs[KEY_FAVORITES_JSON] = encodeFavorites(current)
        }
    }

    override suspend fun removeFavorite(stationId: Int) {
        dataStore.edit { prefs ->
            val updated = decodeFavorites(prefs[KEY_FAVORITES_JSON])
                .filterNot { it.stationId == stationId }
            prefs[KEY_FAVORITES_JSON] = encodeFavorites(updated)
            if (prefs[KEY_SELECTED_STATION_ID] == stationId) {
                prefs.remove(KEY_SELECTED_STATION_ID)
            }
        }
    }

    override suspend fun saveCachedFeed(feed: AirQualityFeed) {
        dataStore.edit { prefs ->
            prefs[KEY_CACHED_FEED_JSON] = json.encodeToString(AirQualityFeed.serializer(), feed)
            val current = decodeFavorites(prefs[KEY_FAVORITES_JSON])
            if (current.any { it.stationId == feed.stationId }) {
                prefs[KEY_FAVORITES_JSON] = encodeFavorites(mergeFeedIntoFavorites(current, feed))
            }
        }
    }

    override suspend fun updateFavoriteFromFeed(feed: AirQualityFeed) {
        dataStore.edit { prefs ->
            val current = decodeFavorites(prefs[KEY_FAVORITES_JSON])
            if (current.any { it.stationId == feed.stationId }) {
                prefs[KEY_FAVORITES_JSON] = encodeFavorites(mergeFeedIntoFavorites(current, feed))
            }
        }
    }

    private fun mergeFeedIntoFavorites(
        favorites: List<FavoriteStation>,
        feed: AirQualityFeed
    ): List<FavoriteStation> {
        return favorites.map { fav ->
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
    }

    override suspend fun setAqiStandard(standard: AqiStandard) {
        dataStore.edit { prefs ->
            prefs[KEY_AQI_STANDARD] = standard.code
        }
    }

    override suspend fun saveLastLocation(coords: GeoCoordinates) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_LOCATION_JSON] = json.encodeToString(GeoCoordinates.serializer(), coords)
        }
    }

    override suspend fun setCustomWaqiToken(token: String) {
        val trimmed = token.trim()
        dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(KEY_CUSTOM_WAQI_TOKEN)
            } else {
                prefs[KEY_CUSTOM_WAQI_TOKEN] = trimmed
            }
        }
    }

    override suspend fun setWidgetCornerStyle(style: WidgetCornerStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_WIDGET_CORNER_STYLE] = style.code
        }
    }

    override suspend fun setAqiTextWeight(weight: AqiTextWeight) {
        dataStore.edit { prefs ->
            prefs[KEY_AQI_TEXT_WEIGHT] = weight.code
        }
    }

    override suspend fun setAqiColorPalette(palette: AqiColorPalette) {
        dataStore.edit { prefs ->
            prefs[KEY_AQI_COLOR_PALETTE] = palette.code
        }
    }

    override suspend fun setMeasurementUnit(unit: MeasurementUnit) {
        dataStore.edit { prefs ->
            prefs[KEY_MEASUREMENT_UNIT] = unit.code
        }
    }

    override suspend fun setRefreshInterval(interval: RefreshInterval) {
        dataStore.edit { prefs ->
            prefs[KEY_REFRESH_INTERVAL_MINUTES] = interval.minutes
        }
    }

    override suspend fun setAppThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_APP_THEME_MODE] = mode.code
        }
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = language.code
        }
    }

    override suspend fun setWidgetVisualStyle(style: WidgetVisualStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_WIDGET_VISUAL_STYLE] = style.code
        }
    }

    override suspend fun setWidgetScrimDensity(density: WidgetScrimDensity) {
        dataStore.edit { prefs ->
            prefs[KEY_WIDGET_SCRIM_DENSITY] = density.code
        }
    }

    private fun encodeFavorites(favorites: List<FavoriteStation>): String {
        return json.encodeToString(ListSerializer(FavoriteStation.serializer()), favorites)
    }

    private fun decodeFavorites(raw: String?): List<FavoriteStation> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(ListSerializer(FavoriteStation.serializer()), raw)
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun decodeCachedFeed(raw: String?): AirQualityFeed? {
        if (raw.isNullOrBlank()) return null
        return try {
            json.decodeFromString(AirQualityFeed.serializer(), raw)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun decodeLocation(raw: String?): GeoCoordinates? {
        if (raw.isNullOrBlank()) return null
        return try {
            json.decodeFromString(GeoCoordinates.serializer(), raw)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    companion object {
        internal val KEY_SELECTED_STATION_ID = intPreferencesKey("selected_station_id")
        internal val KEY_FAVORITES_JSON = stringPreferencesKey("favorites_json")
        internal val KEY_CACHED_FEED_JSON = stringPreferencesKey("cached_feed_json")
        internal val KEY_AQI_STANDARD = stringPreferencesKey("aqi_standard")
        internal val KEY_LAST_LOCATION_JSON = stringPreferencesKey("last_location_json")
        internal val KEY_CUSTOM_WAQI_TOKEN = stringPreferencesKey("custom_waqi_token")
        internal val KEY_WIDGET_CORNER_STYLE = stringPreferencesKey("widget_corner_style")
        internal val KEY_AQI_TEXT_WEIGHT = stringPreferencesKey("aqi_text_weight")
        internal val KEY_AQI_COLOR_PALETTE = stringPreferencesKey("aqi_color_palette")
        internal val KEY_MEASUREMENT_UNIT = stringPreferencesKey("measurement_unit")
        internal val KEY_REFRESH_INTERVAL_MINUTES = longPreferencesKey("refresh_interval_minutes")
        internal val KEY_APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        internal val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        internal val KEY_WIDGET_VISUAL_STYLE = stringPreferencesKey("widget_visual_style")
        internal val KEY_WIDGET_SCRIM_DENSITY = stringPreferencesKey("widget_scrim_density")
    }
}
