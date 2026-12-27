package com.weatheraqi.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PollutantLabelsTest {
    @Test
    fun formatsPollutantNamesAndNumbersCleanly() {
        assertEquals("PM2.5", formatPollutantName("pm25"))
        assertEquals("PM10", formatPollutantName("PM10"))
        assertEquals("O₃", formatPollutantName("o3"))
        assertEquals("NO₂", formatPollutantName("no2"))
        assertEquals("SO₂", formatPollutantName("so2"))
        assertEquals("CO", formatPollutantName("co"))
        assertEquals("—", formatPollutantName(null))
        assertEquals("—", formatPollutantName("  "))

        assertEquals("45", formatMetricValue(45.0))
        assertEquals("18.5", formatMetricValue(18.5))
    }
}
