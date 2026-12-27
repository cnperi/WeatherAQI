package com.weatheraqi.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class StationNameFormatterTest {

    @Test
    fun formatsStationNameAccordingToChineseOrEnglishLanguageRule() {
        val bilingual = "Vocational College, Dongying (东营职业学院)"
        assertEquals("东营职业学院", StationNameFormatter.formatStationName(bilingual, isEnglish = false))
        assertEquals(
            "Vocational College, Dongying",
            StationNameFormatter.formatStationName(bilingual, isEnglish = true)
        )

        val shinan = "Shinan, Qingdao (青岛市南)"
        assertEquals("青岛市南", StationNameFormatter.formatStationName(shinan, isEnglish = false))
        assertEquals("Shinan, Qingdao", StationNameFormatter.formatStationName(shinan, isEnglish = true))

        val englishOnly = "Jackson St, San Jose, California"
        assertEquals(englishOnly, StationNameFormatter.formatStationName(englishOnly, isEnglish = false))
        assertEquals(englishOnly, StationNameFormatter.formatStationName(englishOnly, isEnglish = true))

        val pureChinese = "东营职业学院"
        assertEquals(pureChinese, StationNameFormatter.formatStationName(pureChinese, isEnglish = false))
        assertEquals(pureChinese, StationNameFormatter.formatStationName(pureChinese, isEnglish = true))
    }

    @Test
    fun formatsCompactShortStationNamesForMiniWidgetAndMapBubbles() {
        val bilingual = "Vocational College, Dongying (东营职业学院)"
        assertEquals("东营职业学院", StationNameFormatter.formatShortStationName(bilingual, isEnglish = false))
        assertEquals("Dongying", StationNameFormatter.formatShortStationName(bilingual, isEnglish = true))

        assertEquals("Jackson St", StationNameFormatter.formatShortStationName("Jackson St, San Jose", isEnglish = true))
        assertEquals("浦东", StationNameFormatter.formatShortStationName("Pudong, Shanghai (浦东, 上海)", isEnglish = false))
        assertEquals("Pudong", StationNameFormatter.formatShortStationName("Pudong, Shanghai (浦东, 上海)", isEnglish = true))
    }

    @Test
    fun formatsWindDirectionAndWeatherCodesInBothLanguages() {
        assertEquals("东北风", StationNameFormatter.formatWindDirection(45.0, isEnglish = false))
        assertEquals("NE", StationNameFormatter.formatWindDirection(45.0, isEnglish = true))
        assertEquals("北风", StationNameFormatter.formatWindDirection(355.0, isEnglish = false))
        assertEquals("W", StationNameFormatter.formatWindDirection(270.0, isEnglish = true))
        assertNull(StationNameFormatter.formatWindDirection(null, isEnglish = false))

        assertEquals("晴", StationNameFormatter.formatWeatherCode(0, isEnglish = false))
        assertEquals("Clear", StationNameFormatter.formatWeatherCode(0, isEnglish = true))
        assertEquals("多云", StationNameFormatter.formatWeatherCode(2, isEnglish = false))
        assertEquals("Rainy", StationNameFormatter.formatWeatherCode(61, isEnglish = true))
        assertEquals("雪", StationNameFormatter.formatWeatherCode(73, isEnglish = false))
        assertNull(StationNameFormatter.formatWeatherCode(null, isEnglish = true))
    }

    @Test
    fun resolvesAppLanguageAgainstSystemLocale() {
        assertFalse(AppLanguage.ZH.resolveIsEnglish(Locale.US))
        assertTrue(AppLanguage.EN.resolveIsEnglish(Locale.SIMPLIFIED_CHINESE))
        assertFalse(AppLanguage.SYSTEM.resolveIsEnglish(Locale.SIMPLIFIED_CHINESE))
        assertTrue(AppLanguage.SYSTEM.resolveIsEnglish(Locale.US))
    }
}
