package com.weatheraqi.app.ui

import java.util.Locale

fun formatPollutantName(code: String?): String = when (code?.lowercase(Locale.ROOT)?.trim()) {
    "pm25" -> "PM2.5"
    "pm10" -> "PM10"
    "o3" -> "O₃"
    "no2" -> "NO₂"
    "so2" -> "SO₂"
    "co" -> "CO"
    "uvi" -> "UVI"
    null, "" -> "—"
    else -> code.uppercase(Locale.ROOT)
}

fun formatMetricValue(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) {
        asLong.toString()
    } else {
        String.format(Locale.ROOT, "%.1f", value)
    }
}
