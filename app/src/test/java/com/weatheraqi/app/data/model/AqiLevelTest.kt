package com.weatheraqi.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AqiLevelTest {

    @Test
    fun mapsAllBoundaryValuesAccurately() {
        assertEquals(AqiLevel.UNKNOWN, AqiLevel.fromAqi(null))
        assertEquals(AqiLevel.UNKNOWN, AqiLevel.fromAqi(-1))
        assertEquals(AqiLevel.UNKNOWN, AqiLevel.fromAqi(-100))

        assertEquals(AqiLevel.GOOD, AqiLevel.fromAqi(0))
        assertEquals(AqiLevel.GOOD, AqiLevel.fromAqi(50))

        assertEquals(AqiLevel.MODERATE, AqiLevel.fromAqi(51))
        assertEquals(AqiLevel.MODERATE, AqiLevel.fromAqi(100))

        assertEquals(AqiLevel.UNHEALTHY_SENSITIVE, AqiLevel.fromAqi(101))
        assertEquals(AqiLevel.UNHEALTHY_SENSITIVE, AqiLevel.fromAqi(150))

        assertEquals(AqiLevel.UNHEALTHY, AqiLevel.fromAqi(151))
        assertEquals(AqiLevel.UNHEALTHY, AqiLevel.fromAqi(200))

        assertEquals(AqiLevel.VERY_UNHEALTHY, AqiLevel.fromAqi(201))
        assertEquals(AqiLevel.VERY_UNHEALTHY, AqiLevel.fromAqi(300))

        assertEquals(AqiLevel.HAZARDOUS, AqiLevel.fromAqi(301))
        assertEquals(AqiLevel.HAZARDOUS, AqiLevel.fromAqi(500))
    }

    @Test
    fun colorsAndLabelsMatchMvpSpec() {
        assertEquals("优", AqiLevel.GOOD.label)
        assertEquals(0xFF009966, AqiLevel.GOOD.colorArgb)

        assertEquals("良", AqiLevel.MODERATE.label)
        assertEquals(0xFFFFDE33, AqiLevel.MODERATE.colorArgb)

        assertEquals("轻度污染", AqiLevel.UNHEALTHY_SENSITIVE.label)
        assertEquals(0xFFFF9933, AqiLevel.UNHEALTHY_SENSITIVE.colorArgb)

        assertEquals("中度污染", AqiLevel.UNHEALTHY.label)
        assertEquals(0xFFCC0033, AqiLevel.UNHEALTHY.colorArgb)

        assertEquals("重度污染", AqiLevel.VERY_UNHEALTHY.label)
        assertEquals(0xFF660099, AqiLevel.VERY_UNHEALTHY.colorArgb)

        assertEquals("严重污染", AqiLevel.HAZARDOUS.label)
        assertEquals(0xFF7E0023, AqiLevel.HAZARDOUS.colorArgb)

        assertEquals("无数据", AqiLevel.UNKNOWN.label)
    }
}
