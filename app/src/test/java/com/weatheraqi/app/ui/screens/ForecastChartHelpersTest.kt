package com.weatheraqi.app.ui.screens

import com.weatheraqi.app.data.model.DailyForecastPoint
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ForecastChartHelpersTest {

    @Test
    fun formatsShortForecastDayAndComputesChartScale() {
        assertEquals("12/26", formatShortForecastDay("2026-12-26"))
        assertEquals("01/03", formatShortForecastDay("2027-01-03"))

        val lowPoints = listOf(DailyForecastPoint("2026-12-26", avg = 30, min = 15, max = 45))
        assertEquals(100f, computeChartMaxScale(lowPoints, isAqiScale = true), 1e-4f)

        val highPoints = listOf(DailyForecastPoint("2026-12-26", avg = 140, min = 90, max = 185))
        assertEquals(200f, computeChartMaxScale(highPoints, isAqiScale = true), 1e-4f)

        val uviPoints = listOf(DailyForecastPoint("2026-12-26", avg = 4, min = 1, max = 7))
        assertEquals(9f, computeChartMaxScale(uviPoints, isAqiScale = false), 1e-4f)
    }

    @Test
    fun filtersFromYesterdayMarksTodayAndDefaultsSelectionToToday() {
        val today = LocalDate.of(2026, 12, 26)
        val raw = listOf(
            DailyForecastPoint("2026-12-24", avg = 66, min = 33, max = 83),
            DailyForecastPoint("2026-12-25", avg = 68, min = 35, max = 95),
            DailyForecastPoint("2026-12-26", avg = 46, min = 24, max = 68),
            DailyForecastPoint("2026-12-27", avg = 108, min = 60, max = 140),
            DailyForecastPoint("2026-12-28", avg = 98, min = 50, max = 130)
        )

        val filtered = filterForecastPointsFromYesterday(raw, today)
        assertEquals(listOf("2026-12-25", "2026-12-26", "2026-12-27", "2026-12-28"), filtered.map { it.day })
        assertEquals(1, defaultSelectedForecastIndex(filtered, today))

        assertEquals("12/25", formatForecastAxisLabel("2026-12-25", today))
        assertEquals("今天", formatForecastAxisLabel("2026-12-26", today))
        assertEquals("12/27", formatForecastAxisLabel("2026-12-27", today))

        assertEquals("昨天（2026-12-25）", formatForecastDetailDate("2026-12-25", today))
        assertEquals("今天（2026-12-26）", formatForecastDetailDate("2026-12-26", today))
        assertEquals("2026-12-27", formatForecastDetailDate("2026-12-27", today))
    }

    @Test
    fun fallsBackToRecentPointsWhenAllCachedDaysAreStale() {
        val today = LocalDate.of(2026, 12, 26)
        val stale = listOf(
            DailyForecastPoint("2026-12-20", avg = 40, min = 20, max = 60),
            DailyForecastPoint("2026-12-21", avg = 50, min = 25, max = 75)
        )

        val filtered = filterForecastPointsFromYesterday(stale, today)
        assertEquals(listOf("2026-12-20", "2026-12-21"), filtered.map { it.day })
        assertEquals(0, defaultSelectedForecastIndex(filtered, today))
    }
}
