package com.weatheraqi.app.ui.screens

import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiStandardConverter
import com.weatheraqi.app.data.model.FavoriteStation
import com.weatheraqi.app.data.model.StationNameFormatter
import com.weatheraqi.app.ui.WeatherAqiUiState
import kotlin.math.roundToInt

data class MapStationPin(
    val key: String,
    val stationId: Int?,
    val fullName: String,
    val shortName: String,
    val aqi: Int?,
    val updatedAt: String?,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean,
    val currentTag: String = "当前"
) {
    val level: AqiLevel
        get() = AqiLevel.fromAqi(aqi)

    val bubbleLabel: String
        get() {
            val prefix = if (isCurrentLocation) "$shortName($currentTag)" else shortName
            return "$prefix ${aqi?.toString() ?: "—"}"
        }
}

data class FavoritesMapData(
    val pins: List<MapStationPin>,
    val missingCoordCount: Int
)

fun buildFavoritesMapData(
    uiState: WeatherAqiUiState,
    isEnglish: Boolean = false
): FavoritesMapData {
    val displayFeed = uiState.displayFeed
    val pins = mutableListOf<MapStationPin>()
    var missingCoords = 0
    val currentTag = if (isEnglish) "Here" else "当前"

    val activeCurrentStationId = if (uiState.selectedStationId == null) displayFeed?.stationId else null

    uiState.favorites.forEach { fav ->
        val matchesFeed = displayFeed != null && displayFeed.stationId == fav.stationId
        val lat = fav.latitude ?: if (matchesFeed) displayFeed?.latitude else null
        val lng = fav.longitude ?: if (matchesFeed) displayFeed?.longitude else null

        if (lat == null || lng == null) {
            missingCoords++
            return@forEach
        }

        val resolvedAqi = resolveFavoriteDisplayAqi(
            fav = fav,
            standard = uiState.aqiStandard,
            matchingFeedAqi = if (matchesFeed) displayFeed?.aqi else null
        )

        pins.add(
            MapStationPin(
                key = "fav_${fav.stationId}",
                stationId = fav.stationId,
                fullName = StationNameFormatter.formatStationName(fav.name, isEnglish),
                shortName = StationNameFormatter.formatShortStationName(fav.name, isEnglish),
                aqi = resolvedAqi,
                updatedAt = fav.lastUpdated ?: if (matchesFeed) displayFeed?.observedAt else null,
                latitude = lat,
                longitude = lng,
                isCurrentLocation = activeCurrentStationId != null && activeCurrentStationId == fav.stationId,
                currentTag = currentTag
            )
        )
    }

    val hasCurrentPin = pins.any { it.isCurrentLocation }
    if (!hasCurrentPin) {
        val curLat = displayFeed?.takeIf { uiState.selectedStationId == null }?.latitude
            ?: uiState.lastLocation?.latitude
        val curLng = displayFeed?.takeIf { uiState.selectedStationId == null }?.longitude
            ?: uiState.lastLocation?.longitude

        if (curLat != null && curLng != null) {
            val curFeed = displayFeed?.takeIf { uiState.selectedStationId == null }
            val fallbackCurrent = if (isEnglish) "Current Location" else "当前位置"
            val formattedFull = curFeed?.stationName?.let {
                StationNameFormatter.formatStationName(it, isEnglish)
            } ?: fallbackCurrent
            val formattedShort = curFeed?.stationName?.let {
                StationNameFormatter.formatShortStationName(it, isEnglish)
            } ?: fallbackCurrent
            pins.add(
                0,
                MapStationPin(
                    key = "current_location",
                    stationId = null,
                    fullName = formattedFull,
                    shortName = formattedShort,
                    aqi = curFeed?.aqi,
                    updatedAt = curFeed?.observedAt,
                    latitude = curLat,
                    longitude = curLng,
                    isCurrentLocation = true,
                    currentTag = currentTag
                )
            )
        }
    }

    return FavoritesMapData(pins = pins, missingCoordCount = missingCoords)
}

fun resolveFavoriteDisplayAqi(
    fav: FavoriteStation,
    standard: AqiStandard,
    matchingFeedAqi: Int? = null
): Int? {
    if (matchingFeedAqi != null) return matchingFeedAqi
    if (standard == AqiStandard.CN_HJ633 && fav.lastKnownPm25 != null) {
        return AqiStandardConverter.usPm25AqiToCn(fav.lastKnownPm25).roundToInt()
    }
    return fav.lastKnownAqi
}
