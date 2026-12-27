package com.weatheraqi.app.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenMeteoWeatherEnricherTest {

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
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("openmeteo/$name")) {
            "Missing fixture: openmeteo/$name"
        }
        return stream.bufferedReader().use { it.readText() }
    }

    @Test
    fun fetchesAndParsesCurrentWeatherWithMetricUnits() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(readFixture("current_normal.json")))
        val enricher = OpenMeteoWeatherEnricher(
            api = OpenMeteoNetworkFactory.createService(baseUrl = server.url("/").toString())
        )

        val weather = enricher.fetchWeather(latitude = 37.45, longitude = 118.68)
        assertNotNull(weather)
        assertEquals(-0.8, weather!!.temperatureC!!, 1e-6)
        assertEquals(58.0, weather.humidityPercent!!, 1e-6)
        assertEquals(1026.4, weather.pressureHpa!!, 1e-6)
        assertEquals(3.2, weather.windMs!!, 1e-6)
        assertEquals(45.0, weather.windDirectionDeg!!, 1e-6)
        assertEquals(2, weather.weatherCode)
        assertEquals("Open-Meteo", weather.source)

        val path = server.takeRequest().path.orEmpty()
        assertTrue(path.startsWith("/v1/forecast?"))
        assertTrue(path.contains("latitude=37.45"))
        assertTrue(path.contains("longitude=118.68"))
        assertTrue(path.contains("wind_speed_unit=ms"))
    }

    @Test
    fun returnsNullGracefullyOnHttpErrorMalformedJsonOrMissingFields() = runTest {
        server.enqueue(MockResponse().setResponseCode(503).setBody("Service Unavailable"))
        server.enqueue(MockResponse().setResponseCode(200).setBody("not-json"))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"current":{}}"""))

        val enricher = OpenMeteoWeatherEnricher(
            api = OpenMeteoNetworkFactory.createService(baseUrl = server.url("/").toString())
        )

        assertNull(enricher.fetchWeather(37.45, 118.68))
        assertNull(enricher.fetchWeather(37.45, 118.68))
        assertNull(enricher.fetchWeather(37.45, 118.68))
    }
}
