package com.weatheraqi.app.ui.screens

import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.DailyForecast
import com.weatheraqi.app.data.model.FavoriteStation
import com.weatheraqi.app.data.model.GeoCoordinates
import com.weatheraqi.app.data.model.PollutantMetrics
import com.weatheraqi.app.data.model.WeatherMetrics
import com.weatheraqi.app.ui.WeatherAqiUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesMapModelsTest {

    private fun sampleFeed(
        stationId: Int = 9001,
        name: String = "Dongying (东营职业学院)",
        aqi: Int = 150,
        pm25: Double = 150.0,
        lat: Double = 37.45,
        lng: Double = 118.68
    ) = AirQualityFeed(
        stationId = stationId,
        stationName = name,
        aqi = aqi,
        dominantPollutant = "pm25",
        latitude = lat,
        longitude = lng,
        stationUrl = null,
        observedAt = "2026-12-26 08:00:00",
        timeZone = "+08:00",
        observedIso = null,
        pollutants = PollutantMetrics(pm25 = pm25),
        weather = WeatherMetrics(),
        forecast = DailyForecast(),
        attributions = emptyList(),
        fetchedAtEpochMillis = 1000L
    )

    @Test
    fun buildsPinsForFavoritesAndCurrentLocationAndCountsMissingCoords() {
        val state = WeatherAqiUiState(
            selectedStationId = null,
            feed = sampleFeed(),
            aqiStandard = AqiStandard.CN_HJ633,
            favorites = listOf(
                FavoriteStation(
                    stationId = 1451,
                    name = "Shanghai (上海)",
                    lastKnownAqi = 150,
                    lastKnownPm25 = 150.0,
                    latitude = 31.20,
                    longitude = 121.45
                ),
                FavoriteStation(
                    stationId = 1452,
                    name = "Legacy No Coords",
                    lastKnownAqi = 60
                )
            )
        )

        val mapData = buildFavoritesMapData(state)
        assertEquals(1, mapData.missingCoordCount)
        assertEquals(2, mapData.pins.size)

        val currentPin = mapData.pins[0]
        assertTrue(currentPin.isCurrentLocation)
        assertEquals("东营职业学院(当前) 76", currentPin.bubbleLabel)

        val shanghaiPin = mapData.pins[1]
        assertFalse(shanghaiPin.isCurrentLocation)
        assertEquals(76, shanghaiPin.aqi)
        assertEquals("上海 76", shanghaiPin.bubbleLabel)

        val enMapData = buildFavoritesMapData(state, isEnglish = true)
        assertEquals("Dongying(Here) 76", enMapData.pins[0].bubbleLabel)
        assertEquals("Shanghai 76", enMapData.pins[1].bubbleLabel)
    }

    @Test
    fun deduplicatesCurrentLocationWhenAlreadyFavorited() {
        val feed = sampleFeed(stationId = 1451, name = "Shanghai (上海)", lat = 31.20, lng = 121.45)
        val state = WeatherAqiUiState(
            selectedStationId = null,
            feed = feed,
            lastLocation = GeoCoordinates(31.20, 121.45),
            favorites = listOf(
                FavoriteStation(
                    stationId = 1451,
                    name = "Shanghai (上海)",
                    lastKnownAqi = 150,
                    latitude = 31.20,
                    longitude = 121.45
                )
            )
        )

        val mapData = buildFavoritesMapData(state)
        assertEquals(0, mapData.missingCoordCount)
        assertEquals(1, mapData.pins.size)
        assertTrue(mapData.pins[0].isCurrentLocation)
        assertEquals("上海(当前) 150", mapData.pins[0].bubbleLabel)
    }
}
