package com.weatheraqi.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AqiColorResolverTest {

    @Test
    fun resolvesTonalSoftGrayAndUniformWhitePalettes() {
        val tonalOrange = AqiColorResolver.resolve(AqiLevel.UNHEALTHY_SENSITIVE, AqiColorPalette.TONAL)
        assertEquals(0xFFFF9933, tonalOrange.bgArgb)
        assertEquals(0xFF662E00, tonalOrange.fgArgb)

        val tonalYellow = AqiColorResolver.resolve(AqiLevel.MODERATE, AqiColorPalette.TONAL)
        assertEquals(0xFFFFDE33, tonalYellow.bgArgb)
        assertEquals(0xFF624800, tonalYellow.fgArgb)

        val grayOrange = AqiColorResolver.resolve(AqiLevel.UNHEALTHY_SENSITIVE, AqiColorPalette.SOFT_GRAY)
        assertEquals(0xFFFF9933, grayOrange.bgArgb)
        assertEquals(0xFF424242, grayOrange.fgArgb)

        val whiteOrange = AqiColorResolver.resolve(AqiLevel.UNHEALTHY_SENSITIVE, AqiColorPalette.UNIFORM_WHITE)
        assertEquals(0xFFE67E22, whiteOrange.bgArgb)
        assertEquals(0xFFFFFFFF, whiteOrange.fgArgb)
    }

    @Test
    fun parsesUnknownCodesToSafeDefaults() {
        assertEquals(WidgetCornerStyle.LARGE, WidgetCornerStyle.fromCode("unknown"))
        assertEquals(AqiTextWeight.REGULAR, AqiTextWeight.fromCode(null))
        assertEquals(AqiColorPalette.TONAL, AqiColorPalette.fromCode(""))
        assertEquals(MeasurementUnit.METRIC, MeasurementUnit.fromCode("invalid"))
        assertEquals(RefreshInterval.HOUR_1, RefreshInterval.fromMinutes(999L))
        assertEquals(RefreshInterval.MIN_15, RefreshInterval.fromMinutes(15L))
        assertEquals(RefreshInterval.HOUR_6, RefreshInterval.fromMinutes(360L))
    }

    @Test
    fun convertsMetricWeatherToImperialAccurately() {
        assertEquals(32.0, WeatherUnitConverter.celsiusToFahrenheit(0.0), 1e-6)
        assertEquals(23.0, WeatherUnitConverter.celsiusToFahrenheit(-5.0), 1e-6)
        assertEquals(68.0, WeatherUnitConverter.celsiusToFahrenheit(20.0), 1e-6)
        assertEquals(22.369, WeatherUnitConverter.msToMph(10.0), 0.01)
        assertEquals(29.92, WeatherUnitConverter.hpaToInHg(1013.25), 0.01)
    }
}
