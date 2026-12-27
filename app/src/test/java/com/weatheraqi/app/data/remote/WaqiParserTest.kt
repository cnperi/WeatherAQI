package com.weatheraqi.app.data.remote

import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.WaqiError
import com.weatheraqi.app.data.model.WaqiResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaqiParserTest {

    private val parser = WaqiParser()

    private fun readFixture(name: String): String {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("waqi/$name")) {
            "Missing test fixture: waqi/$name"
        }
        return stream.bufferedReader().use { it.readText() }
    }

    @Test
    fun parsesNormalFeedWithPollutantsWeatherForecastAndAttributions() {
        val result = parser.parseFeed(readFixture("feed_normal.json"), nowEpochMillis = 123456789L)
        assertTrue(result is WaqiResult.Success)
        val feed = (result as WaqiResult.Success).data

        assertEquals(1451, feed.stationId)
        assertEquals("Shanghai (上海)", feed.stationName)
        assertEquals(73, feed.aqi)
        assertEquals(AqiLevel.MODERATE, feed.level)
        assertEquals("pm25", feed.dominantPollutant)
        assertEquals(31.2047372, feed.latitude!!, 1e-6)
        assertEquals(121.4489017, feed.longitude!!, 1e-6)
        assertEquals("2026-12-24 17:00:00", feed.observedAt)
        assertEquals("+08:00", feed.timeZone)
        assertEquals(123456789L, feed.fetchedAtEpochMillis)

        assertEquals(73.0, feed.pollutants.pm25!!, 1e-6)
        assertEquals(45.0, feed.pollutants.pm10!!, 1e-6)
        assertEquals(31.2, feed.pollutants.o3!!, 1e-6)
        assertEquals(22.8, feed.pollutants.no2!!, 1e-6)
        assertEquals(4.1, feed.pollutants.so2!!, 1e-6)
        assertEquals(6.4, feed.pollutants.co!!, 1e-6)

        assertEquals(18.5, feed.weather.temperatureC!!, 1e-6)
        assertEquals(56.0, feed.weather.humidityPercent!!, 1e-6)
        assertEquals(1018.5, feed.weather.pressureHpa!!, 1e-6)
        assertEquals(2.3, feed.weather.windMs!!, 1e-6)

        assertEquals(2, feed.forecast.pm25.size)
        assertEquals("2026-12-24", feed.forecast.pm25[0].day)
        assertEquals(68, feed.forecast.pm25[0].avg)
        assertEquals(46, feed.forecast.pm25[0].min)
        assertEquals(89, feed.forecast.pm25[0].max)
        assertEquals(1, feed.forecast.pm10.size)
        assertEquals(2, feed.forecast.o3.size)
        assertEquals(1, feed.forecast.uvi.size)

        assertEquals(2, feed.attributions.size)
        assertEquals("Shanghai Environment Monitoring Center (SEMC)", feed.attributions[0].name)
        assertEquals("https://sthj.sh.gov.cn/", feed.attributions[0].url)
    }

    @Test
    fun parsesDashAqiAndMissingForecastGracefully() {
        val result = parser.parseFeed(readFixture("feed_dash_aqi.json"), nowEpochMillis = 100L)
        assertTrue(result is WaqiResult.Success)
        val feed = (result as WaqiResult.Success).data

        assertEquals(9001, feed.stationId)
        assertNull(feed.aqi)
        assertEquals(AqiLevel.UNKNOWN, feed.level)
        assertNull(feed.dominantPollutant)
        assertEquals(19.0, feed.pollutants.pm25!!, 1e-6)
        assertNull(feed.pollutants.pm10)
        assertNull(feed.weather.temperatureC)
        assertTrue(feed.forecast.isEmpty)
        assertTrue(feed.attributions.isEmpty())
    }

    @Test
    fun parsesStringNumericAqiAndMissingOptionalObjects() {
        val result = parser.parseFeed(readFixture("feed_missing_optional.json"), nowEpochMillis = 200L)
        assertTrue(result is WaqiResult.Success)
        val feed = (result as WaqiResult.Success).data

        assertEquals(7788, feed.stationId)
        assertEquals("站点 #7788", feed.stationName)
        assertEquals(135, feed.aqi)
        assertEquals(AqiLevel.UNHEALTHY_SENSITIVE, feed.level)
        assertNull(feed.latitude)
        assertNull(feed.longitude)
        assertTrue(feed.forecast.isEmpty)
    }

    @Test
    fun mapsKnownWaqiErrorsAndUnknownErrorString() {
        val invalidKey = parser.parseFeed(readFixture("error_invalid_key.json"))
        assertEquals(WaqiResult.Failure(WaqiError.InvalidToken), invalidKey)

        val unknownStation = parser.parseFeed(readFixture("error_unknown_station.json"))
        assertEquals(WaqiResult.Failure(WaqiError.UnknownStation), unknownStation)

        val overQuota = parser.parseFeed(readFixture("error_over_quota.json"))
        assertEquals(WaqiResult.Failure(WaqiError.OverQuota), overQuota)

        val other = parser.parseFeed("""{"status":"error","data":"Temporary maintenance"}""")
        assertEquals(WaqiResult.Failure(WaqiError.ApiError("Temporary maintenance")), other)
    }

    @Test
    fun parsesSearchResultsIncludingDashAqiAndSkipsMalformedEntries() {
        val result = parser.parseSearch(readFixture("search_normal.json"))
        assertTrue(result is WaqiResult.Success)
        val items = (result as WaqiResult.Success).data

        assertEquals(2, items.size)
        assertEquals(1451, items[0].uid)
        assertEquals("Shanghai (上海)", items[0].name)
        assertEquals(73, items[0].aqi)
        assertEquals(AqiLevel.MODERATE, items[0].level)

        assertEquals(1452, items[1].uid)
        assertNull(items[1].aqi)
        assertEquals(AqiLevel.UNKNOWN, items[1].level)
    }

    @Test
    fun handlesMalformedNonJsonPayloadWithoutThrowing() {
        val feedRes = parser.parseFeed("<html>502 Bad Gateway</html>")
        assertTrue(feedRes is WaqiResult.Failure && feedRes.error is WaqiError.ParseError)

        val searchRes = parser.parseSearch("")
        assertTrue(searchRes is WaqiResult.Failure && searchRes.error is WaqiError.ParseError)
    }
}
