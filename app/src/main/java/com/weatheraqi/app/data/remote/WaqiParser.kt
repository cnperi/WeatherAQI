package com.weatheraqi.app.data.remote

import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.Attribution
import com.weatheraqi.app.data.model.DailyForecast
import com.weatheraqi.app.data.model.DailyForecastPoint
import com.weatheraqi.app.data.model.PollutantMetrics
import com.weatheraqi.app.data.model.SearchStationItem
import com.weatheraqi.app.data.model.WaqiError
import com.weatheraqi.app.data.model.WaqiResult
import com.weatheraqi.app.data.model.WeatherMetrics
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class WaqiParser(
    private val json: Json = defaultJson()
) {
    fun parseFeed(
        rawJson: String,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): WaqiResult<AirQualityFeed> {
        val envelope = decodeEnvelope(rawJson) ?: return WaqiResult.Failure(
            WaqiError.ParseError("响应不是合法的 JSON 结构")
        )
        return when (envelope.status?.lowercase()) {
            "ok" -> {
                val dataElement = envelope.data
                if (dataElement !is JsonObject) {
                    return WaqiResult.Failure(WaqiError.ParseError("feed data 缺失或格式异常"))
                }
                val dto = try {
                    json.decodeFromJsonElement(WaqiFeedDto.serializer(), dataElement)
                } catch (e: SerializationException) {
                    return WaqiResult.Failure(WaqiError.ParseError(e.message ?: "feed 字段解析失败"))
                }
                val stationId = dto.idx ?: return WaqiResult.Failure(
                    WaqiError.ParseError("站点 ID（idx）缺失")
                )
                val stationName = dto.city?.name?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: "站点 #$stationId"
                val geo = dto.city?.geo
                val iaqi = dto.iaqi.orEmpty()

                val feed = AirQualityFeed(
                    stationId = stationId,
                    stationName = stationName,
                    aqi = parseAqiElement(dto.aqi),
                    dominantPollutant = dto.dominantPol?.trim()?.takeIf { it.isNotEmpty() },
                    latitude = geo?.getOrNull(0),
                    longitude = geo?.getOrNull(1),
                    stationUrl = dto.city?.url?.trim()?.takeIf { it.isNotEmpty() },
                    observedAt = dto.time?.s?.trim()?.takeIf { it.isNotEmpty() },
                    timeZone = dto.time?.tz?.trim()?.takeIf { it.isNotEmpty() },
                    observedIso = dto.time?.iso?.trim()?.takeIf { it.isNotEmpty() },
                    pollutants = PollutantMetrics(
                        pm25 = iaqi["pm25"]?.v,
                        pm10 = iaqi["pm10"]?.v,
                        o3 = iaqi["o3"]?.v,
                        no2 = iaqi["no2"]?.v,
                        so2 = iaqi["so2"]?.v,
                        co = iaqi["co"]?.v
                    ),
                    weather = WeatherMetrics(
                        temperatureC = iaqi["t"]?.v,
                        humidityPercent = iaqi["h"]?.v,
                        pressureHpa = iaqi["p"]?.v,
                        windMs = iaqi["w"]?.v,
                        source = "WAQI 监测站"
                    ),
                    forecast = DailyForecast(
                        pm25 = mapForecastList(dto.forecast?.daily?.pm25),
                        pm10 = mapForecastList(dto.forecast?.daily?.pm10),
                        o3 = mapForecastList(dto.forecast?.daily?.o3),
                        uvi = mapForecastList(dto.forecast?.daily?.uvi)
                    ),
                    attributions = dto.attributions
                        .orEmpty()
                        .mapNotNull { attr ->
                            val name = attr.name?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                            Attribution(
                                name = name,
                                url = attr.url?.trim()?.takeIf { it.isNotEmpty() }
                            )
                        },
                    fetchedAtEpochMillis = nowEpochMillis
                )
                WaqiResult.Success(feed)
            }

            "error" -> WaqiResult.Failure(mapApiError(extractErrorText(envelope.data)))
            else -> WaqiResult.Failure(
                WaqiError.ParseError("未知状态字段：${envelope.status ?: "null"}")
            )
        }
    }

    fun parseSearch(rawJson: String): WaqiResult<List<SearchStationItem>> {
        val envelope = decodeEnvelope(rawJson) ?: return WaqiResult.Failure(
            WaqiError.ParseError("响应不是合法的 JSON 结构")
        )
        return when (envelope.status?.lowercase()) {
            "ok" -> {
                val dataElement = envelope.data
                if (dataElement !is JsonArray) {
                    return WaqiResult.Failure(WaqiError.ParseError("search data 不是数组"))
                }
                val dtos = try {
                    json.decodeFromJsonElement(ListSerializer(WaqiSearchItemDto.serializer()), dataElement)
                } catch (e: SerializationException) {
                    return WaqiResult.Failure(WaqiError.ParseError(e.message ?: "搜索结果解析失败"))
                }
                val items = dtos.mapNotNull { dto ->
                    val uid = dto.uid ?: return@mapNotNull null
                    val name = dto.station?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val geo = dto.station.geo
                    SearchStationItem(
                        uid = uid,
                        name = name,
                        aqi = parseAqiElement(dto.aqi),
                        latitude = geo?.getOrNull(0),
                        longitude = geo?.getOrNull(1),
                        observedAt = dto.time?.stime?.trim()?.takeIf { it.isNotEmpty() }
                    )
                }
                WaqiResult.Success(items)
            }

            "error" -> WaqiResult.Failure(mapApiError(extractErrorText(envelope.data)))
            else -> WaqiResult.Failure(
                WaqiError.ParseError("未知状态字段：${envelope.status ?: "null"}")
            )
        }
    }

    private fun decodeEnvelope(rawJson: String): WaqiEnvelopeDto? {
        if (rawJson.isBlank()) return null
        return try {
            json.decodeFromString(WaqiEnvelopeDto.serializer(), rawJson)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun extractErrorText(data: JsonElement?): String {
        val primitive = data as? JsonPrimitive
        return primitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: "未知接口错误"
    }

    private fun mapForecastList(raw: List<WaqiForecastDayDto>?): List<DailyForecastPoint> {
        return raw.orEmpty().mapNotNull { item ->
            val day = item.day?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            DailyForecastPoint(
                day = day,
                avg = item.avg,
                min = item.min,
                max = item.max
            )
        }
    }

    companion object {
        fun defaultJson(): Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

        internal fun parseAqiElement(element: JsonElement?): Int? {
            val primitive = element as? JsonPrimitive ?: return null
            val content = primitive.contentOrNull?.trim() ?: return null
            if (content.isEmpty() || content == "-") return null
            val value = content.toIntOrNull() ?: return null
            return value.takeIf { it >= 0 }
        }

        internal fun mapApiError(rawError: String): WaqiError {
            return when {
                rawError.equals("Invalid key", ignoreCase = true) -> WaqiError.InvalidToken
                rawError.equals("Unknown station", ignoreCase = true) -> WaqiError.UnknownStation
                rawError.equals("Over quota", ignoreCase = true) -> WaqiError.OverQuota
                else -> WaqiError.ApiError(rawError)
            }
        }
    }
}
