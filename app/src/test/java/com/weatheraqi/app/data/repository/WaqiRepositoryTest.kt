package com.weatheraqi.app.data.repository

import com.weatheraqi.app.data.model.WaqiError
import com.weatheraqi.app.data.model.WaqiResult
import com.weatheraqi.app.data.model.WeatherMetrics
import com.weatheraqi.app.data.remote.WaqiNetworkFactory
import com.weatheraqi.app.data.remote.WeatherEnricher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WaqiRepositoryTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun readFixture(name: String): String {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("waqi/$name")) {
            "Missing test fixture: waqi/$name"
        }
        return stream.bufferedReader().use { it.readText() }
    }

    private fun createRepo(token: String = "unit-test-token"): WaqiRepository {
        val service = WaqiNetworkFactory.createService(baseUrl = server.url("/").toString())
        return WaqiRepository(
            api = service,
            tokenProvider = { token },
            clockMillis = { 999L }
        )
    }

    @Test
    fun missingTokenReturnsErrorWithoutMakingHttpCall() = runTest {
        val repo = createRepo(token = "")
        val result = repo.fetchCurrentLocationFeed()

        assertEquals(WaqiResult.Failure(WaqiError.MissingToken), result)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun blankSearchKeywordReturnsEmptyListWithoutMakingHttpCall() = runTest {
        val repo = createRepo()
        val result = repo.searchStations("   ")

        assertEquals(WaqiResult.Success(emptyList<Any>()), result)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun fetchCurrentLocationStationGeoAndSearchBuildExpectedUrls() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(readFixture("feed_normal.json")))
        server.enqueue(MockResponse().setResponseCode(200).setBody(readFixture("feed_normal.json")))
        server.enqueue(MockResponse().setResponseCode(200).setBody(readFixture("feed_normal.json")))
        server.enqueue(MockResponse().setResponseCode(200).setBody(readFixture("search_normal.json")))

        val repo = createRepo(token = "unit-test-token")

        val hereRes = repo.fetchCurrentLocationFeed()
        assertTrue(hereRes is WaqiResult.Success)
        assertEquals("/feed/here/?token=unit-test-token", server.takeRequest().path)

        val stationRes = repo.fetchStationFeed(1451)
        assertTrue(stationRes is WaqiResult.Success)
        assertEquals("/feed/@1451/?token=unit-test-token", server.takeRequest().path)

        val geoRes = repo.fetchGeoFeed(31.2, 121.4)
        assertTrue(geoRes is WaqiResult.Success)
        assertEquals("/feed/geo:31.2;121.4/?token=unit-test-token", server.takeRequest().path)

        val searchRes = repo.searchStations("Shanghai")
        assertTrue(searchRes is WaqiResult.Success)
        assertEquals(2, (searchRes as WaqiResult.Success).data.size)
        assertEquals("/search/?keyword=Shanghai&token=unit-test-token", server.takeRequest().path)
    }

    @Test
    fun http500ReturnsNetworkErrorWithoutCrashing() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("Internal Server Error"))
        val repo = createRepo()

        val result = repo.fetchCurrentLocationFeed()
        assertTrue(result is WaqiResult.Failure && result.error is WaqiError.NetworkError)
        val msg = (result as WaqiResult.Failure).error.userMessage
        assertTrue(msg.contains("500"))
    }

    @Test
    fun connectionFailureRedactsTokenIfPresent() = runTest {
        val secretLike = "unit-test-secret-value"
        val repo = createRepo(token = secretLike)
        server.shutdown()

        val result = repo.fetchCurrentLocationFeed()
        assertTrue(result is WaqiResult.Failure && result.error is WaqiError.NetworkError)
        assertFalse((result as WaqiResult.Failure).error.userMessage.contains(secretLike))
    }

    @Test
    fun enrichesWeatherFromOpenMeteoAndFallsBackToWaqiWhenUnavailable() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(readFixture("feed_normal.json")))
        server.enqueue(MockResponse().setResponseCode(200).setBody(readFixture("feed_normal.json")))

        val service = WaqiNetworkFactory.createService(baseUrl = server.url("/").toString())

        val enrichedRepo = WaqiRepository(
            api = service,
            tokenProvider = { "unit-test-token" },
            weatherEnricher = object : WeatherEnricher {
                override suspend fun fetchWeather(latitude: Double, longitude: Double): WeatherMetrics {
                    return WeatherMetrics(
                        temperatureC = -0.8,
                        humidityPercent = 58.0,
                        pressureHpa = 1026.4,
                        windMs = 3.2,
                        source = "Open-Meteo"
                    )
                }
            }
        )
        val enrichedRes = enrichedRepo.fetchCurrentLocationFeed() as WaqiResult.Success
        assertEquals(-0.8, enrichedRes.data.weather.temperatureC!!, 1e-6)
        assertEquals("Open-Meteo", enrichedRes.data.weather.source)

        val fallbackRepo = WaqiRepository(
            api = service,
            tokenProvider = { "unit-test-token" },
            weatherEnricher = object : WeatherEnricher {
                override suspend fun fetchWeather(latitude: Double, longitude: Double): WeatherMetrics? = null
            }
        )
        val fallbackRes = fallbackRepo.fetchCurrentLocationFeed() as WaqiResult.Success
        assertEquals(18.5, fallbackRes.data.weather.temperatureC!!, 1e-6)
        assertEquals("WAQI 监测站", fallbackRes.data.weather.source)
    }
}
