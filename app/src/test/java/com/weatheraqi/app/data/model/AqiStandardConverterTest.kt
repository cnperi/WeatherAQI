package com.weatheraqi.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AqiStandardConverterTest {

    @Test
    fun convertsUsPm25BreakpointsToChinaHj633Accurately() {
        // US 50 (~12 ug/m3) -> CN ~17 (Good)
        assertEquals(17.0, AqiStandardConverter.usPm25AqiToCn(50.0), 1.0)
        // US 100 (~35.4 ug/m3) -> CN ~51 (Good/Moderate boundary)
        assertEquals(51.0, AqiStandardConverter.usPm25AqiToCn(100.0), 1.0)
        // US 150 (~55.4 ug/m3) -> CN ~76 (Moderate, vs US Unhealthy for Sensitive)
        assertEquals(76.0, AqiStandardConverter.usPm25AqiToCn(150.0), 1.0)
        // US 200 (~150.4 ug/m3) -> CN ~200 (Unhealthy in both)
        assertEquals(200.0, AqiStandardConverter.usPm25AqiToCn(200.0), 1.0)
        // US 300 (~250.4 ug/m3) -> CN ~300
        assertEquals(300.0, AqiStandardConverter.usPm25AqiToCn(300.0), 1.0)
    }

    @Test
    fun convertsUsPm10BreakpointsToChinaHj633Accurately() {
        // US 50 (54 ug/m3) -> CN ~52
        assertEquals(52.0, AqiStandardConverter.usPm10AqiToCn(50.0), 1.0)
        // US 100 (154 ug/m3) -> CN ~102
        assertEquals(102.0, AqiStandardConverter.usPm10AqiToCn(100.0), 1.0)
    }

    @Test
    fun applyStandardUpdatesHeadlinePollutantsAndForecastForChinaStandard() {
        val usFeed = AirQualityFeed(
            stationId = 1451,
            stationName = "Shanghai (上海)",
            aqi = 150,
            dominantPollutant = "pm25",
            latitude = 31.2,
            longitude = 121.4,
            stationUrl = null,
            observedAt = "2026-12-24 18:00:00",
            timeZone = "+08:00",
            observedIso = null,
            pollutants = PollutantMetrics(pm25 = 150.0, pm10 = 45.0, o3 = 30.0),
            weather = WeatherMetrics(),
            forecast = DailyForecast(
                pm25 = listOf(DailyForecastPoint(day = "2026-12-25", avg = 150, min = 100, max = 160))
            ),
            attributions = emptyList(),
            fetchedAtEpochMillis = 100L
        )

        // US standard keeps original
        assertEquals(usFeed, AqiStandardConverter.applyStandard(usFeed, AqiStandard.US_EPA))

        // CN standard drops US 150 (PM2.5 ~55.4 ug/m3) down to CN ~76 (Moderate)
        val cnFeed = AqiStandardConverter.applyStandard(usFeed, AqiStandard.CN_HJ633)
        assertEquals(76, cnFeed.aqi)
        assertEquals(AqiLevel.MODERATE, cnFeed.level)
        assertEquals("pm25", cnFeed.dominantPollutant)
        assertEquals(76.0, cnFeed.pollutants.pm25!!, 1.0)
        assertEquals(76, cnFeed.forecast.pm25.first().avg)
        assertEquals(51, cnFeed.forecast.pm25.first().min)
    }
}
