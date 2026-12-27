package com.weatheraqi.app.data.model

/**
 * US EPA AQI levels and colors aligned with aqicn.org.
 */
enum class AqiLevel(
    val label: String,
    val detailLabel: String,
    val colorArgb: Long,
    val onColorArgb: Long
) {
    GOOD(
        label = "优",
        detailLabel = "空气质量令人满意",
        colorArgb = 0xFF009966,
        onColorArgb = 0xFFFFFFFF
    ),
    MODERATE(
        label = "良",
        detailLabel = "空气质量可接受",
        colorArgb = 0xFFFFDE33,
        onColorArgb = 0xFF1A1A1A
    ),
    UNHEALTHY_SENSITIVE(
        label = "轻度污染",
        detailLabel = "对敏感人群不健康",
        colorArgb = 0xFFFF9933,
        onColorArgb = 0xFF1A1A1A
    ),
    UNHEALTHY(
        label = "中度污染",
        detailLabel = "不健康",
        colorArgb = 0xFFCC0033,
        onColorArgb = 0xFFFFFFFF
    ),
    VERY_UNHEALTHY(
        label = "重度污染",
        detailLabel = "非常不健康",
        colorArgb = 0xFF660099,
        onColorArgb = 0xFFFFFFFF
    ),
    HAZARDOUS(
        label = "严重污染",
        detailLabel = "危险",
        colorArgb = 0xFF7E0023,
        onColorArgb = 0xFFFFFFFF
    ),
    UNKNOWN(
        label = "无数据",
        detailLabel = "暂无有效监测数据",
        colorArgb = 0xFF9E9E9E,
        onColorArgb = 0xFFFFFFFF
    );

    companion object {
        fun fromAqi(aqi: Int?): AqiLevel = when {
            aqi == null || aqi < 0 -> UNKNOWN
            aqi <= 50 -> GOOD
            aqi <= 100 -> MODERATE
            aqi <= 150 -> UNHEALTHY_SENSITIVE
            aqi <= 200 -> UNHEALTHY
            aqi <= 300 -> VERY_UNHEALTHY
            else -> HAZARDOUS
        }
    }
}
