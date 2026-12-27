package com.weatheraqi.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class AirQualityFeed(
    val stationId: Int,
    val stationName: String,
    val aqi: Int?,
    val dominantPollutant: String?,
    val latitude: Double?,
    val longitude: Double?,
    val stationUrl: String?,
    val observedAt: String?,
    val timeZone: String?,
    val observedIso: String?,
    val pollutants: PollutantMetrics,
    val weather: WeatherMetrics,
    val forecast: DailyForecast,
    val attributions: List<Attribution>,
    val fetchedAtEpochMillis: Long
) {
    val level: AqiLevel
        get() = AqiLevel.fromAqi(aqi)
}

@Serializable
data class PollutantMetrics(
    val pm25: Double? = null,
    val pm10: Double? = null,
    val o3: Double? = null,
    val no2: Double? = null,
    val so2: Double? = null,
    val co: Double? = null
)

@Serializable
data class WeatherMetrics(
    val temperatureC: Double? = null,
    val humidityPercent: Double? = null,
    val pressureHpa: Double? = null,
    val windMs: Double? = null,
    val windDirectionDeg: Double? = null,
    val weatherCode: Int? = null,
    val source: String? = null
)

@Serializable
data class DailyForecast(
    val pm25: List<DailyForecastPoint> = emptyList(),
    val pm10: List<DailyForecastPoint> = emptyList(),
    val o3: List<DailyForecastPoint> = emptyList(),
    val uvi: List<DailyForecastPoint> = emptyList()
) {
    val isEmpty: Boolean
        get() = pm25.isEmpty() && pm10.isEmpty() && o3.isEmpty() && uvi.isEmpty()
}

@Serializable
data class DailyForecastPoint(
    val day: String,
    val avg: Int? = null,
    val min: Int? = null,
    val max: Int? = null
)

@Serializable
data class Attribution(
    val name: String,
    val url: String? = null
)

@Serializable
data class SearchStationItem(
    val uid: Int,
    val name: String,
    val aqi: Int?,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val observedAt: String? = null
) {
    val level: AqiLevel
        get() = AqiLevel.fromAqi(aqi)
}

@Serializable
data class FavoriteStation(
    val stationId: Int,
    val name: String,
    val lastKnownAqi: Int? = null,
    val lastUpdated: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val lastKnownPm25: Double? = null
)

sealed interface WaqiError {
    val userMessage: String

    data object MissingToken : WaqiError {
        override val userMessage: String = "未配置 WAQI Token，请前往「设置 → WAQI API Token」粘贴免费申请的 Token 后刷新"
    }

    data object InvalidToken : WaqiError {
        override val userMessage: String = "WAQI Token 无效，请检查配置是否正确"
    }

    data object UnknownStation : WaqiError {
        override val userMessage: String = "未找到对应监测站点"
    }

    data object OverQuota : WaqiError {
        override val userMessage: String = "WAQI 接口调用已超出配额，请稍后再试"
    }

    data class ApiError(val rawMessage: String) : WaqiError {
        override val userMessage: String = "数据源返回错误：$rawMessage"
    }

    data class NetworkError(val detail: String) : WaqiError {
        override val userMessage: String = "网络连接失败：$detail"
    }

    data class ParseError(val detail: String) : WaqiError {
        override val userMessage: String = "数据解析失败：$detail"
    }
}

sealed interface WaqiResult<out T> {
    data class Success<T>(val data: T) : WaqiResult<T>
    data class Failure(val error: WaqiError) : WaqiResult<Nothing>
}
