package com.weatheraqi.app.data.repository

import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.SearchStationItem
import com.weatheraqi.app.data.model.WaqiError
import com.weatheraqi.app.data.model.WaqiResult
import com.weatheraqi.app.data.remote.WaqiApiService
import com.weatheraqi.app.data.remote.WaqiParser
import com.weatheraqi.app.data.remote.WeatherEnricher
import com.weatheraqi.app.isTokenConfigured
import kotlinx.coroutines.CancellationException
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException

class WaqiRepository(
    private val api: WaqiApiService,
    private val tokenProvider: suspend () -> String,
    private val parser: WaqiParser = WaqiParser(),
    private val weatherEnricher: WeatherEnricher? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun fetchCurrentLocationFeed(): WaqiResult<AirQualityFeed> {
        return executeFeedRequest { token -> api.getHereFeed(token) }
    }

    suspend fun fetchStationFeed(stationId: Int): WaqiResult<AirQualityFeed> {
        return executeFeedRequest { token -> api.getStationFeed(stationId, token) }
    }

    suspend fun fetchGeoFeed(lat: Double, lng: Double): WaqiResult<AirQualityFeed> {
        return executeFeedRequest { token -> api.getGeoFeed(lat, lng, token) }
    }

    suspend fun searchStations(keyword: String): WaqiResult<List<SearchStationItem>> {
        val query = keyword.trim()
        if (query.isEmpty()) {
            return WaqiResult.Success(emptyList())
        }
        val token = resolveToken() ?: return WaqiResult.Failure(WaqiError.MissingToken)
        return executeRawCall(token) { api.searchStations(query, token) }
            .let { rawResult ->
                when (rawResult) {
                    is WaqiResult.Success -> parser.parseSearch(rawResult.data)
                    is WaqiResult.Failure -> rawResult
                }
            }
    }

    private suspend fun executeFeedRequest(
        call: suspend (String) -> Response<ResponseBody>
    ): WaqiResult<AirQualityFeed> {
        val token = resolveToken() ?: return WaqiResult.Failure(WaqiError.MissingToken)
        return when (val rawResult = executeRawCall(token) { call(token) }) {
            is WaqiResult.Success -> when (val parsed = parser.parseFeed(rawResult.data, clockMillis())) {
                is WaqiResult.Success -> WaqiResult.Success(enrichWeatherIfAvailable(parsed.data))
                is WaqiResult.Failure -> parsed
            }
            is WaqiResult.Failure -> rawResult
        }
    }

    private suspend fun enrichWeatherIfAvailable(feed: AirQualityFeed): AirQualityFeed {
        val enricher = weatherEnricher ?: return feed
        val lat = feed.latitude ?: return feed
        val lng = feed.longitude ?: return feed
        val externalWeather = enricher.fetchWeather(lat, lng) ?: return feed
        return feed.copy(weather = externalWeather)
    }

    private suspend fun executeRawCall(
        token: String,
        call: suspend () -> Response<ResponseBody>
    ): WaqiResult<String> {
        val response = try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            return WaqiResult.Failure(
                WaqiError.NetworkError(sanitizeErrorText(e.message ?: "请检查网络连接", token))
            )
        } catch (e: Exception) {
            return WaqiResult.Failure(
                WaqiError.NetworkError(sanitizeErrorText(e.message ?: "请求异常", token))
            )
        }

        val bodyText = try {
            if (response.isSuccessful) {
                response.body()?.use { it.string() }.orEmpty()
            } else {
                response.errorBody()?.use { it.string() }
                return WaqiResult.Failure(
                    WaqiError.NetworkError("服务响应异常（HTTP ${response.code()}）")
                )
            }
        } catch (e: IOException) {
            return WaqiResult.Failure(
                WaqiError.NetworkError(sanitizeErrorText(e.message ?: "读取响应失败", token))
            )
        }

        return WaqiResult.Success(bodyText)
    }

    private suspend fun resolveToken(): String? {
        val token = tokenProvider().trim()
        return token.takeIf { isTokenConfigured(it) }
    }

    private fun sanitizeErrorText(message: String, token: String): String {
        return if (token.isNotEmpty()) {
            message.replace(token, "***")
        } else {
            message
        }
    }
}
