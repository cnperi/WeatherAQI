package com.weatheraqi.app.widget

import com.weatheraqi.app.data.local.StoredAppState
import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.AppLanguage
import com.weatheraqi.app.data.model.AppThemeMode
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiColorResolver
import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.DailyForecast
import com.weatheraqi.app.data.model.FavoriteStation
import com.weatheraqi.app.data.model.PollutantMetrics
import com.weatheraqi.app.data.model.WeatherMetrics
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.data.model.WidgetVisualStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class WidgetSnapshotTest {

    private fun sampleFeed(
        stationId: Int = 1451,
        name: String = "Shanghai (上海)",
        aqi: Int? = 150,
        pm25: Double? = 150.0,
        dom: String? = "pm25",
        observedAt: String? = "2026-12-24 17:00:00"
    ) = AirQualityFeed(
        stationId = stationId,
        stationName = name,
        aqi = aqi,
        dominantPollutant = dom,
        latitude = 31.2,
        longitude = 121.4,
        stationUrl = null,
        observedAt = observedAt,
        timeZone = "+08:00",
        observedIso = null,
        pollutants = PollutantMetrics(pm25 = pm25),
        weather = WeatherMetrics(
            temperatureC = -7.7,
            humidityPercent = 32.0,
            windMs = 4.3,
            windDirectionDeg = 45.0,
            weatherCode = 2
        ),
        forecast = DailyForecast(),
        attributions = emptyList(),
        fetchedAtEpochMillis = 1000L
    )

    @Test
    fun mapsMatchingCachedFeedWithLocalizedCityTimeStandardAndTheme() {
        val zhSnapshot = WidgetSnapshot.fromStoredState(
            StoredAppState(
                selectedStationId = 1451,
                cachedFeed = sampleFeed(),
                aqiStandard = AqiStandard.US_EPA,
                widgetCornerStyle = WidgetCornerStyle.SMALL,
                aqiTextWeight = AqiTextWeight.BOLD,
                aqiColorPalette = AqiColorPalette.TONAL,
                appLanguage = AppLanguage.ZH,
                appThemeMode = AppThemeMode.DARK,
                widgetVisualStyle = WidgetVisualStyle.THEMED
            ),
            systemLocale = Locale.SIMPLIFIED_CHINESE
        )
        assertTrue(zhSnapshot.hasData)
        assertTrue(zhSnapshot.isDarkTheme)
        assertFalse(zhSnapshot.isEnglish)
        assertEquals(WidgetVisualStyle.THEMED, zhSnapshot.visualStyle)
        assertEquals("上海", zhSnapshot.stationName)
        assertEquals("上海", zhSnapshot.shortStationName)
        assertEquals("150", zhSnapshot.aqiText)
        assertEquals("轻度污染", zhSnapshot.levelLabel)
        assertEquals("美标", zhSnapshot.standardShortLabel)
        assertEquals("17:00", zhSnapshot.shortTimeText)
        assertEquals("美标 17:00", zhSnapshot.miniFooterText)
        assertEquals("-7.7°C", zhSnapshot.weatherTempText)
        assertEquals("多云", zhSnapshot.weatherDescText)
        assertEquals("主污 PM2.5 · 湿度 32% · 东北风 4.3m/s", zhSnapshot.bottomMetaLine)
        assertEquals(WidgetCornerStyle.SMALL, zhSnapshot.cornerStyle)
        assertEquals(AqiTextWeight.BOLD, zhSnapshot.aqiTextWeight)
        assertEquals(
            AqiColorResolver.resolve(AqiLevel.UNHEALTHY_SENSITIVE, AqiColorPalette.TONAL).fgArgb,
            zhSnapshot.fgColorArgb
        )

        val enSnapshot = WidgetSnapshot.fromStoredState(
            StoredAppState(
                selectedStationId = 1451,
                cachedFeed = sampleFeed(name = "Vocational College, Dongying (东营职业学院)"),
                aqiStandard = AqiStandard.CN_HJ633,
                aqiColorPalette = AqiColorPalette.UNIFORM_WHITE,
                appLanguage = AppLanguage.EN,
                appThemeMode = AppThemeMode.LIGHT,
                widgetVisualStyle = WidgetVisualStyle.CLASSIC_SOLID
            ),
            systemLocale = Locale.SIMPLIFIED_CHINESE
        )
        assertTrue(enSnapshot.hasData)
        assertFalse(enSnapshot.isDarkTheme)
        assertTrue(enSnapshot.isEnglish)
        assertEquals(WidgetVisualStyle.CLASSIC_SOLID, enSnapshot.visualStyle)
        assertEquals("Vocational College, Dongying", enSnapshot.stationName)
        assertEquals("Dongying", enSnapshot.shortStationName)
        assertEquals("76", enSnapshot.aqiText)
        assertEquals("Moderate", enSnapshot.levelLabel)
        assertEquals("CN", enSnapshot.standardShortLabel)
        assertEquals("CN 17:00", enSnapshot.miniFooterText)
        assertEquals("Dom PM2.5 · Hum 32% · NE 4.3m/s", enSnapshot.bottomMetaLine)
        assertEquals(
            AqiColorResolver.resolve(AqiLevel.MODERATE, AqiColorPalette.UNIFORM_WHITE).bgArgb,
            enSnapshot.bgColorArgb
        )
    }

    @Test
    fun extractsShortCityNameForNonChineseAndMissingObservedTime() {
        assertEquals("Tokyo", WidgetSnapshot.extractShortCityName("Tokyo, Japan", isEnglish = false))
        val snapshot = WidgetSnapshot.fromStoredState(
            StoredAppState(
                selectedStationId = null,
                cachedFeed = sampleFeed(aqi = null, pm25 = null, dom = null, observedAt = null),
                appLanguage = AppLanguage.ZH
            ),
            systemLocale = Locale.SIMPLIFIED_CHINESE
        )

        assertTrue(snapshot.hasData)
        assertEquals("—", snapshot.aqiText)
        assertEquals("无数据", snapshot.levelLabel)
        assertNull(snapshot.dominantPollutant)
        assertEquals("已更新", snapshot.updatedAtText)
        assertEquals("美标", snapshot.miniFooterText)
    }

    @Test
    fun fallsBackToPendingSnapshotWhenCacheMissingOrMismatched() {
        val ipEmpty = WidgetSnapshot.fromStoredState(
            StoredAppState(appLanguage = AppLanguage.ZH),
            systemLocale = Locale.SIMPLIFIED_CHINESE
        )
        assertFalse(ipEmpty.hasData)
        assertEquals("当前位置", ipEmpty.shortStationName)
        assertEquals("美标 待刷新", ipEmpty.miniFooterText)

        val favPending = WidgetSnapshot.fromStoredState(
            StoredAppState(
                selectedStationId = 2001,
                favorites = listOf(FavoriteStation(2001, "Beijing (北京)")),
                cachedFeed = sampleFeed(stationId = 1451),
                appLanguage = AppLanguage.EN
            )
        )
        assertFalse(favPending.hasData)
        assertEquals("Beijing", favPending.stationName)
        assertEquals("US Pending", favPending.miniFooterText)
    }

    @Test
    fun resolvesScenicWeatherScrimAndAqiDigitContrastForDayNightAndRain() {
        val dayClear = WidgetSnapshot.fromStoredState(
            StoredAppState(
                selectedStationId = 1451,
                cachedFeed = sampleFeed(aqi = 46, pm25 = 46.0),
                widgetVisualStyle = WidgetVisualStyle.WEATHER_SCENIC,
                appLanguage = AppLanguage.ZH
            ),
            currentHour = 13
        )
        assertEquals(WidgetVisualStyle.WEATHER_SCENIC, dayClear.visualStyle)
        assertEquals(WidgetScrimDensity.DEEP, dayClear.scrimDensity)
        assertFalse(dayClear.scenicUsesLightScrim)
        assertEquals(0xFF4AE88AL, dayClear.scenicAqiTextArgb)

        val nightClear = WidgetSnapshot.fromStoredState(
            StoredAppState(
                selectedStationId = 1451,
                cachedFeed = sampleFeed(aqi = 70, pm25 = 70.0),
                widgetVisualStyle = WidgetVisualStyle.WEATHER_SCENIC,
                widgetScrimDensity = WidgetScrimDensity.MEDIUM,
                appLanguage = AppLanguage.ZH
            ),
            currentHour = 22
        )
        assertEquals(WidgetScrimDensity.MEDIUM, nightClear.scrimDensity)
        assertFalse(nightClear.scenicUsesLightScrim)
        assertTrue(nightClear.isNightScene)
        assertEquals(0xFFFFE048L, nightClear.scenicAqiTextArgb)

        val rainyFeed = sampleFeed(aqi = 120, pm25 = 120.0).copy(
            weather = WeatherMetrics(temperatureC = 14.0, weatherCode = 61)
        )
        val dayRain = WidgetSnapshot.fromStoredState(
            StoredAppState(
                selectedStationId = 1451,
                cachedFeed = rainyFeed,
                widgetVisualStyle = WidgetVisualStyle.WEATHER_SCENIC,
                widgetScrimDensity = WidgetScrimDensity.LIGHT,
                appLanguage = AppLanguage.ZH
            ),
            currentHour = 13
        )
        assertEquals(WidgetScrimDensity.LIGHT, dayRain.scrimDensity)
        assertFalse(dayRain.scenicUsesLightScrim)
        assertEquals(0xFFFF9E44L, dayRain.scenicAqiTextArgb)
    }
}
