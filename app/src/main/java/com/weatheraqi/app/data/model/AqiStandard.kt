package com.weatheraqi.app.data.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

enum class AqiStandard(
    val code: String,
    val shortLabel: String,
    val fullLabel: String
) {
    US_EPA(
        code = "US_EPA",
        shortLabel = "美标",
        fullLabel = "美国标准（US EPA）"
    ),
    CN_HJ633(
        code = "CN_HJ633",
        shortLabel = "国标",
        fullLabel = "中国标准（HJ 633）"
    );

    companion object {
        fun fromCode(code: String?): AqiStandard =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: US_EPA
    }
}

@Serializable
data class GeoCoordinates(
    val latitude: Double,
    val longitude: Double
)

object AqiStandardConverter {

    private data class Breakpoint(
        val cLow: Double,
        val cHigh: Double,
        val iLow: Double,
        val iHigh: Double
    )

    // Classic US EPA 2012 PM2.5 (24h, ug/m3) breakpoints used by WAQI/AQICN
    private val usPm25Table = listOf(
        Breakpoint(0.0, 12.0, 0.0, 50.0),
        Breakpoint(12.1, 35.4, 51.0, 100.0),
        Breakpoint(35.5, 55.4, 101.0, 150.0),
        Breakpoint(55.5, 150.4, 151.0, 200.0),
        Breakpoint(150.5, 250.4, 201.0, 300.0),
        Breakpoint(250.5, 350.4, 301.0, 400.0),
        Breakpoint(350.5, 500.4, 401.0, 500.0)
    )

    // China HJ 633-2012 PM2.5 (24h, ug/m3) breakpoints
    private val cnPm25Table = listOf(
        Breakpoint(0.0, 35.0, 0.0, 50.0),
        Breakpoint(35.0, 75.0, 50.0, 100.0),
        Breakpoint(75.0, 115.0, 100.0, 150.0),
        Breakpoint(115.0, 150.0, 150.0, 200.0),
        Breakpoint(150.0, 250.0, 200.0, 300.0),
        Breakpoint(250.0, 350.0, 300.0, 400.0),
        Breakpoint(350.0, 500.0, 400.0, 500.0)
    )

    // US EPA PM10 (24h, ug/m3) breakpoints
    private val usPm10Table = listOf(
        Breakpoint(0.0, 54.0, 0.0, 50.0),
        Breakpoint(55.0, 154.0, 51.0, 100.0),
        Breakpoint(155.0, 254.0, 101.0, 150.0),
        Breakpoint(255.0, 354.0, 151.0, 200.0),
        Breakpoint(355.0, 424.0, 201.0, 300.0),
        Breakpoint(425.0, 504.0, 301.0, 400.0),
        Breakpoint(505.0, 604.0, 401.0, 500.0)
    )

    // China HJ 633-2012 PM10 (24h, ug/m3) breakpoints
    private val cnPm10Table = listOf(
        Breakpoint(0.0, 50.0, 0.0, 50.0),
        Breakpoint(50.0, 150.0, 50.0, 100.0),
        Breakpoint(150.0, 250.0, 100.0, 150.0),
        Breakpoint(250.0, 350.0, 150.0, 200.0),
        Breakpoint(350.0, 420.0, 200.0, 300.0),
        Breakpoint(420.0, 500.0, 300.0, 400.0),
        Breakpoint(500.0, 600.0, 400.0, 500.0)
    )

    fun usPm25AqiToCn(usAqi: Double): Double {
        if (usAqi <= 0.0) return 0.0
        val ug = aqiToConcentration(usAqi, usPm25Table)
        return concentrationToAqi(ug, cnPm25Table).roundToInt().toDouble()
    }

    fun usPm10AqiToCn(usAqi: Double): Double {
        if (usAqi <= 0.0) return 0.0
        val ug = aqiToConcentration(usAqi, usPm10Table)
        return concentrationToAqi(ug, cnPm10Table).roundToInt().toDouble()
    }

    fun applyStandard(feed: AirQualityFeed, standard: AqiStandard): AirQualityFeed {
        if (standard == AqiStandard.US_EPA) return feed

        val cnPm25 = feed.pollutants.pm25?.let { usPm25AqiToCn(it) }
        val cnPm10 = feed.pollutants.pm10?.let { usPm10AqiToCn(it) }
        val convertedPollutants = feed.pollutants.copy(
            pm25 = cnPm25,
            pm10 = cnPm10
        )

        val candidates = listOfNotNull(
            cnPm25?.let { "pm25" to it },
            cnPm10?.let { "pm10" to it },
            convertedPollutants.o3?.let { "o3" to it },
            convertedPollutants.no2?.let { "no2" to it },
            convertedPollutants.so2?.let { "so2" to it },
            convertedPollutants.co?.let { "co" to it }
        )

        val maxEntry = candidates.maxByOrNull { it.second }
        val convertedAqi = when {
            maxEntry != null -> maxEntry.second.roundToInt()
            feed.aqi != null && feed.dominantPollutant.equals("pm25", ignoreCase = true) ->
                usPm25AqiToCn(feed.aqi.toDouble()).roundToInt()
            feed.aqi != null && feed.dominantPollutant.equals("pm10", ignoreCase = true) ->
                usPm10AqiToCn(feed.aqi.toDouble()).roundToInt()
            else -> feed.aqi
        }
        val convertedDominant = maxEntry?.first ?: feed.dominantPollutant

        val convertedForecast = feed.forecast.copy(
            pm25 = feed.forecast.pm25.map { it.convertWith(::usPm25AqiToCn) },
            pm10 = feed.forecast.pm10.map { it.convertWith(::usPm10AqiToCn) }
        )

        return feed.copy(
            aqi = convertedAqi,
            dominantPollutant = convertedDominant,
            pollutants = convertedPollutants,
            forecast = convertedForecast
        )
    }

    private fun DailyForecastPoint.convertWith(fn: (Double) -> Double): DailyForecastPoint {
        return copy(
            avg = avg?.let { fn(it.toDouble()).roundToInt() },
            min = min?.let { fn(it.toDouble()).roundToInt() },
            max = max?.let { fn(it.toDouble()).roundToInt() }
        )
    }

    private fun aqiToConcentration(aqi: Double, table: List<Breakpoint>): Double {
        val last = table.last()
        if (aqi >= last.iHigh) {
            val slope = (last.cHigh - last.cLow) / (last.iHigh - last.iLow)
            return last.cHigh + (aqi - last.iHigh) * slope
        }
        val bp = table.firstOrNull { aqi <= it.iHigh } ?: last
        if (aqi <= bp.iLow) return bp.cLow
        return ((aqi - bp.iLow) / (bp.iHigh - bp.iLow)) * (bp.cHigh - bp.cLow) + bp.cLow
    }

    private fun concentrationToAqi(conc: Double, table: List<Breakpoint>): Double {
        val last = table.last()
        if (conc >= last.cHigh) {
            val slope = (last.iHigh - last.iLow) / (last.cHigh - last.cLow)
            return last.iHigh + (conc - last.cHigh) * slope
        }
        val bp = table.firstOrNull { conc <= it.cHigh } ?: last
        if (conc <= bp.cLow) return bp.iLow
        return ((conc - bp.cLow) / (bp.cHigh - bp.cLow)) * (bp.iHigh - bp.iLow) + bp.iLow
    }
}
