package com.weatheraqi.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal data class WaqiEnvelopeDto(
    val status: String? = null,
    val data: JsonElement? = null
)

@Serializable
internal data class WaqiFeedDto(
    val aqi: JsonElement? = null,
    val idx: Int? = null,
    val attributions: List<WaqiAttributionDto>? = null,
    val city: WaqiCityDto? = null,
    @SerialName("dominentpol")
    val dominantPol: String? = null,
    val iaqi: Map<String, WaqiIaqiValueDto>? = null,
    val time: WaqiTimeDto? = null,
    val forecast: WaqiForecastDto? = null
)

@Serializable
internal data class WaqiCityDto(
    val geo: List<Double>? = null,
    val name: String? = null,
    val url: String? = null
)

@Serializable
internal data class WaqiIaqiValueDto(
    val v: Double? = null
)

@Serializable
internal data class WaqiTimeDto(
    val s: String? = null,
    val tz: String? = null,
    val iso: String? = null
)

@Serializable
internal data class WaqiForecastDto(
    val daily: WaqiDailyForecastDto? = null
)

@Serializable
internal data class WaqiDailyForecastDto(
    val pm25: List<WaqiForecastDayDto>? = null,
    val pm10: List<WaqiForecastDayDto>? = null,
    val o3: List<WaqiForecastDayDto>? = null,
    val uvi: List<WaqiForecastDayDto>? = null
)

@Serializable
internal data class WaqiForecastDayDto(
    val day: String? = null,
    val avg: Int? = null,
    val min: Int? = null,
    val max: Int? = null
)

@Serializable
internal data class WaqiAttributionDto(
    val name: String? = null,
    val url: String? = null
)

@Serializable
internal data class WaqiSearchItemDto(
    val uid: Int? = null,
    val aqi: JsonElement? = null,
    val time: WaqiSearchTimeDto? = null,
    val station: WaqiSearchStationDto? = null
)

@Serializable
internal data class WaqiSearchStationDto(
    val name: String? = null,
    val geo: List<Double>? = null
)

@Serializable
internal data class WaqiSearchTimeDto(
    val stime: String? = null,
    val tz: String? = null
)
