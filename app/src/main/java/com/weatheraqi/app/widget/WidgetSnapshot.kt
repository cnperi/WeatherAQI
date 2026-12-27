package com.weatheraqi.app.widget

import com.weatheraqi.app.data.local.StoredAppState
import com.weatheraqi.app.data.model.AppThemeMode
import com.weatheraqi.app.data.model.AqiColorResolver
import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.AqiStandardConverter
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.data.model.StationNameFormatter
import com.weatheraqi.app.data.model.WeatherConditionKind
import com.weatheraqi.app.data.model.WeatherUnitConverter
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.data.model.WidgetVisualStyle
import com.weatheraqi.app.ui.formatMetricValue
import com.weatheraqi.app.ui.formatPollutantName
import com.weatheraqi.app.ui.i18n.appStringsFor
import java.time.LocalTime
import java.util.Locale

data class WidgetSnapshot(
    val stationName: String,
    val shortStationName: String,
    val aqiValue: Int?,
    val aqiText: String,
    val levelLabel: String,
    val standardShortLabel: String,
    val dominantPollutant: String?,
    val updatedAtText: String,
    val shortTimeText: String,
    val miniFooterText: String,
    val bgColorArgb: Long,
    val fgColorArgb: Long,
    val levelAccentArgb: Long,
    val levelBadgeFgArgb: Long,
    val visualStyle: WidgetVisualStyle,
    val isDarkTheme: Boolean,
    val isEnglish: Boolean,
    val cornerStyle: WidgetCornerStyle,
    val aqiTextWeight: AqiTextWeight,
    val refreshLabel: String,
    val dominantPrefix: String,
    val weatherTempText: String?,
    val weatherDescText: String?,
    val bottomMetaLine: String?,
    val weatherKind: WeatherConditionKind,
    val isNightScene: Boolean,
    val scenicUsesLightScrim: Boolean,
    val scenicAqiTextArgb: Long,
    val scrimDensity: WidgetScrimDensity,
    val hasData: Boolean
) {
    companion object {
        private const val EMPTY_BG_ARGB = 0xFF37474F
        private const val EMPTY_FG_ARGB = 0xFFFFFFFF

        private fun levelAccent(level: AqiLevel): Long = when (level) {
            AqiLevel.GOOD -> 0xFF22C55E
            AqiLevel.MODERATE -> 0xFFFACC15
            AqiLevel.UNHEALTHY_SENSITIVE -> 0xFFF97316
            AqiLevel.UNHEALTHY -> 0xFFEF4444
            AqiLevel.VERY_UNHEALTHY -> 0xFFA855F7
            AqiLevel.HAZARDOUS -> 0xFF9F1239
            AqiLevel.UNKNOWN -> 0xFF94A3B8
        }

        private fun levelBadgeFg(level: AqiLevel): Long = when (level) {
            AqiLevel.MODERATE -> 0xFF4A3400
            AqiLevel.UNHEALTHY_SENSITIVE -> 0xFF431407
            else -> 0xFFFFFFFF
        }

        internal fun resolveScenicUsesLightScrim(
            @Suppress("UNUSED_PARAMETER") kind: WeatherConditionKind,
            @Suppress("UNUSED_PARAMETER") isNight: Boolean
        ): Boolean {
            // Style 1: Always uses wallpaper-harmonized dark frosted glass scrim across all weather states
            return false
        }

        internal fun resolveScenicAqiTextColor(
            level: AqiLevel,
            usesLightScrim: Boolean
        ): Long {
            return if (usesLightScrim) {
                when (level) {
                    AqiLevel.GOOD -> 0xFF0D8A42
                    AqiLevel.MODERATE -> 0xFFB87A00
                    AqiLevel.UNHEALTHY_SENSITIVE -> 0xFFDC5C0C
                    AqiLevel.UNHEALTHY -> 0xFFCC1834
                    AqiLevel.VERY_UNHEALTHY -> 0xFF7E22CE
                    AqiLevel.HAZARDOUS -> 0xFF881337
                    AqiLevel.UNKNOWN -> 0xFF475569
                }
            } else {
                when (level) {
                    AqiLevel.GOOD -> 0xFF4AE88A
                    AqiLevel.MODERATE -> 0xFFFFE048
                    AqiLevel.UNHEALTHY_SENSITIVE -> 0xFFFF9E44
                    AqiLevel.UNHEALTHY -> 0xFFFF6B7A
                    AqiLevel.VERY_UNHEALTHY -> 0xFFD8B4FE
                    AqiLevel.HAZARDOUS -> 0xFFFDA4AF
                    AqiLevel.UNKNOWN -> 0xFFE2E8F0
                }
            }
        }

        fun fromStoredState(
            stored: StoredAppState,
            systemDark: Boolean = false,
            systemLocale: Locale = Locale.getDefault(),
            currentHour: Int = LocalTime.now().hour
        ): WidgetSnapshot {
            val strings = appStringsFor(stored.appLanguage, systemLocale)
            val isEnglish = strings.isEnglish
            val isDark = when (stored.appThemeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }
            val isNight = currentHour >= 19 || currentHour < 6
            val rawFeed = stored.cachedFeed
            val feedMatches = rawFeed != null && (
                stored.selectedStationId == null || rawFeed.stationId == stored.selectedStationId
                )
            val stdLabel = strings.standardShort(stored.aqiStandard)

            if (rawFeed != null && feedMatches) {
                val feed = AqiStandardConverter.applyStandard(rawFeed, stored.aqiStandard)
                val level = feed.level
                val colors = AqiColorResolver.resolve(level, stored.aqiColorPalette)
                val dom = formatPollutantName(feed.dominantPollutant).takeUnless { it == "—" }
                val shortTime = extractShortTime(feed.observedAt)
                val miniFooter = if (shortTime.isNotEmpty()) "$stdLabel $shortTime" else stdLabel

                val weatherKind = StationNameFormatter.classifyWeatherCode(feed.weather.weatherCode)
                val usesLightScrim = resolveScenicUsesLightScrim(weatherKind, isNight)

                val tempText = feed.weather.temperatureC?.let { c ->
                    if (stored.measurementUnit == MeasurementUnit.IMPERIAL) {
                        "${formatMetricValue(WeatherUnitConverter.celsiusToFahrenheit(c))}°F"
                    } else {
                        "${formatMetricValue(c)}°C"
                    }
                }
                val wxDesc = StationNameFormatter.formatWeatherCode(feed.weather.weatherCode, isEnglish)
                val humText = feed.weather.humidityPercent?.let {
                    "${strings.widgetHumidityPrefix}${formatMetricValue(it)}%"
                }
                val windText = feed.weather.windMs?.let { ms ->
                    val speed = if (stored.measurementUnit == MeasurementUnit.IMPERIAL) {
                        "${formatMetricValue(WeatherUnitConverter.msToMph(ms))}mph"
                    } else {
                        "${formatMetricValue(ms)}m/s"
                    }
                    val dir = StationNameFormatter.formatWindDirection(feed.weather.windDirectionDeg, isEnglish)
                    if (!dir.isNullOrBlank()) "$dir $speed" else speed
                }
                val metaParts = buildList {
                    if (dom != null) add("${strings.widgetDominantPrefix}$dom")
                    if (humText != null) add(humText)
                    if (windText != null) add(windText)
                }

                return WidgetSnapshot(
                    stationName = StationNameFormatter.formatStationName(feed.stationName, isEnglish),
                    shortStationName = StationNameFormatter.formatShortStationName(feed.stationName, isEnglish),
                    aqiValue = feed.aqi,
                    aqiText = feed.aqi?.toString() ?: "—",
                    levelLabel = strings.aqiLevelLabel(level),
                    standardShortLabel = stdLabel,
                    dominantPollutant = dom,
                    updatedAtText = formatWidgetTimestamp(feed.observedAt, strings.widgetUpdated),
                    shortTimeText = shortTime,
                    miniFooterText = miniFooter,
                    bgColorArgb = colors.bgArgb,
                    fgColorArgb = colors.fgArgb,
                    levelAccentArgb = levelAccent(level),
                    levelBadgeFgArgb = levelBadgeFg(level),
                    visualStyle = stored.widgetVisualStyle,
                    isDarkTheme = isDark,
                    isEnglish = isEnglish,
                    cornerStyle = stored.widgetCornerStyle,
                    aqiTextWeight = stored.aqiTextWeight,
                    refreshLabel = strings.refresh,
                    dominantPrefix = strings.widgetDominantPrefix,
                    weatherTempText = tempText,
                    weatherDescText = wxDesc,
                    bottomMetaLine = metaParts.takeIf { it.isNotEmpty() }?.joinToString(" · "),
                    weatherKind = weatherKind,
                    isNightScene = isNight,
                    scenicUsesLightScrim = usesLightScrim,
                    scenicAqiTextArgb = resolveScenicAqiTextColor(level, usesLightScrim),
                    scrimDensity = stored.widgetScrimDensity,
                    hasData = true
                )
            }

            val fallbackRaw = stored.selectedStationId?.let { id ->
                stored.favorites.firstOrNull { it.stationId == id }?.name ?: "${strings.stationPrefix}$id"
            } ?: strings.currentLocation
            val formattedFallback = if (stored.selectedStationId != null) {
                StationNameFormatter.formatStationName(fallbackRaw, isEnglish)
            } else {
                fallbackRaw
            }
            val shortFallback = if (stored.selectedStationId != null) {
                StationNameFormatter.formatShortStationName(fallbackRaw, isEnglish)
            } else {
                fallbackRaw
            }
            val fallbackKind = WeatherConditionKind.PARTLY_CLOUDY
            val fallbackLightScrim = resolveScenicUsesLightScrim(fallbackKind, isNight)

            return WidgetSnapshot(
                stationName = formattedFallback,
                shortStationName = shortFallback,
                aqiValue = null,
                aqiText = "—",
                levelLabel = strings.widgetPending,
                standardShortLabel = stdLabel,
                dominantPollutant = null,
                updatedAtText = strings.widgetTapHint,
                shortTimeText = "",
                miniFooterText = "$stdLabel ${strings.widgetPending}",
                bgColorArgb = EMPTY_BG_ARGB,
                fgColorArgb = EMPTY_FG_ARGB,
                levelAccentArgb = levelAccent(AqiLevel.UNKNOWN),
                levelBadgeFgArgb = levelBadgeFg(AqiLevel.UNKNOWN),
                visualStyle = stored.widgetVisualStyle,
                isDarkTheme = isDark,
                isEnglish = isEnglish,
                cornerStyle = stored.widgetCornerStyle,
                aqiTextWeight = stored.aqiTextWeight,
                refreshLabel = strings.refresh,
                dominantPrefix = strings.widgetDominantPrefix,
                weatherTempText = null,
                weatherDescText = null,
                bottomMetaLine = strings.widgetTapHint,
                weatherKind = fallbackKind,
                isNightScene = isNight,
                scenicUsesLightScrim = fallbackLightScrim,
                scenicAqiTextArgb = resolveScenicAqiTextColor(AqiLevel.UNKNOWN, fallbackLightScrim),
                scrimDensity = stored.widgetScrimDensity,
                hasData = false
            )
        }

        internal fun extractShortCityName(rawName: String, isEnglish: Boolean = false): String {
            return StationNameFormatter.formatShortStationName(rawName, isEnglish)
        }

        internal fun extractShortTime(observedAt: String?): String {
            val trimmed = observedAt?.trim().orEmpty()
            if (trimmed.isEmpty()) return ""
            return if (trimmed.length >= 16 && trimmed[10] == ' ' && trimmed[13] == ':') {
                trimmed.substring(11, 16)
            } else {
                trimmed.takeLast(5)
            }
        }

        internal fun formatWidgetTimestamp(
            observedAt: String?,
            updatedFallback: String = "已更新"
        ): String {
            val trimmed = observedAt?.trim().orEmpty()
            if (trimmed.isEmpty()) return updatedFallback
            return if (trimmed.length >= 16 && trimmed[4] == '-' && trimmed[10] == ' ') {
                trimmed.substring(5, 16)
            } else {
                trimmed
            }
        }
    }
}
