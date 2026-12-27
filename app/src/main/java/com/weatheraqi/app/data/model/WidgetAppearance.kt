package com.weatheraqi.app.data.model

import java.util.Locale

enum class AppThemeMode(
    val code: String,
    val label: String,
    val description: String
) {
    SYSTEM(
        code = "SYSTEM",
        label = "跟随系统（推荐）",
        description = "随手机系统深浅色自动切换"
    ),
    LIGHT(
        code = "LIGHT",
        label = "浅色清透",
        description = "冰蓝渐变底 + 纯白高圆角卡片"
    ),
    DARK(
        code = "DARK",
        label = "深邃深色",
        description = "夜空靛蓝底 + 玻璃质感微光卡片"
    );

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AppLanguage(
    val code: String,
    val label: String,
    val description: String
) {
    SYSTEM(
        code = "SYSTEM",
        label = "跟随系统（推荐）",
        description = "根据手机系统语言自动选择中文或英文"
    ),
    ZH(
        code = "ZH",
        label = "简体中文",
        description = "中文界面，监测站优先显示中文名"
    ),
    EN(
        code = "EN",
        label = "English",
        description = "English UI, station names display English only"
    );

    fun resolveIsEnglish(systemLocale: Locale = Locale.getDefault()): Boolean = when (this) {
        EN -> true
        ZH -> false
        SYSTEM -> !systemLocale.language.equals("zh", ignoreCase = true)
    }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

enum class WidgetVisualStyle(
    val code: String,
    val label: String,
    val description: String
) {
    WEATHER_SCENIC(
        code = "WEATHER_SCENIC",
        label = "天气实况蒙版（推荐）",
        description = "自动读取壁纸主题色 + 柔和天气实况暗调玻璃，AQI 数字按等级着色"
    ),
    THEMED(
        code = "THEMED",
        label = "浅/深主题卡片",
        description = "跟随应用浅色纯白卡或深邃夜空玻璃卡"
    ),
    CLASSIC_SOLID(
        code = "CLASSIC_SOLID",
        label = "经典彩色实底",
        description = "整卡按 AQI 等级着色，搭配下方文字配色方案"
    );

    companion object {
        fun fromCode(code: String?): WidgetVisualStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: WEATHER_SCENIC
    }
}

enum class WidgetScrimDensity(
    val code: String,
    val label: String,
    val alphaTop: Int,
    val alphaBottom: Int
) {
    LIGHT(
        code = "LIGHT",
        label = "轻柔",
        alphaTop = 108,
        alphaBottom = 138
    ),
    MEDIUM(
        code = "MEDIUM",
        label = "适中",
        alphaTop = 132,
        alphaBottom = 164
    ),
    DEEP(
        code = "DEEP",
        label = "深沉",
        alphaTop = 158,
        alphaBottom = 188
    );

    companion object {
        fun fromCode(code: String?): WidgetScrimDensity =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DEEP
    }
}

enum class WidgetCornerStyle(
    val code: String,
    val label: String,
    val description: String
) {
    LARGE(
        code = "LARGE",
        label = "大圆角",
        description = "适配三星等大圆角桌面，四角保留安全边距"
    ),
    SMALL(
        code = "SMALL",
        label = "小圆角",
        description = "铺满整格不内缩，紧凑边距，适合通用桌面"
    );

    companion object {
        fun fromCode(code: String?): WidgetCornerStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LARGE
    }
}

enum class AqiTextWeight(
    val code: String,
    val label: String
) {
    REGULAR(code = "REGULAR", label = "常规（细体）"),
    BOLD(code = "BOLD", label = "加粗（醒目）");

    companion object {
        fun fromCode(code: String?): AqiTextWeight =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: REGULAR
    }
}

enum class AqiColorPalette(
    val code: String,
    val label: String,
    val description: String
) {
    TONAL(
        code = "TONAL",
        label = "同色系深/浅字（推荐）",
        description = "橙配深焦糖棕、黄配深琥珀棕，柔和协调"
    ),
    SOFT_GRAY(
        code = "SOFT_GRAY",
        label = "柔和炭灰高对比",
        description = "浅底配淡雅深灰 #424242，替代刺眼纯黑"
    ),
    UNIFORM_WHITE(
        code = "UNIFORM_WHITE",
        label = "纯白统一风",
        description = "全等级统一白字，黄/橙底色自动略微压深"
    );

    companion object {
        fun fromCode(code: String?): AqiColorPalette =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TONAL
    }
}

data class AqiColors(
    val bgArgb: Long,
    val fgArgb: Long
)

enum class MeasurementUnit(
    val code: String,
    val label: String,
    val summary: String
) {
    METRIC(
        code = "METRIC",
        label = "公制",
        summary = "温度 °C · 风速 m/s · 气压 hPa"
    ),
    IMPERIAL(
        code = "IMPERIAL",
        label = "英制",
        summary = "温度 °F · 风速 mph · 气压 inHg"
    );

    companion object {
        fun fromCode(code: String?): MeasurementUnit =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: METRIC
    }
}

object WeatherUnitConverter {
    fun celsiusToFahrenheit(c: Double): Double = c * 9.0 / 5.0 + 32.0
    fun msToMph(ms: Double): Double = ms * 2.23693629
    fun hpaToInHg(hpa: Double): Double = hpa * 0.02952998
}

enum class RefreshInterval(
    val minutes: Long,
    val label: String
) {
    MIN_15(15L, "15分钟"),
    MIN_30(30L, "30分钟"),
    HOUR_1(60L, "1小时"),
    HOUR_2(120L, "2小时"),
    HOUR_3(180L, "3小时"),
    HOUR_6(360L, "6小时");

    companion object {
        fun fromMinutes(minutes: Long?): RefreshInterval =
            entries.firstOrNull { it.minutes == minutes } ?: HOUR_1
    }
}

object AqiColorResolver {
    fun resolve(level: AqiLevel, palette: AqiColorPalette): AqiColors {
        return when (palette) {
            AqiColorPalette.TONAL -> when (level) {
                AqiLevel.GOOD -> AqiColors(0xFF009966, 0xFFF2FFF9)
                AqiLevel.MODERATE -> AqiColors(0xFFFFDE33, 0xFF624800)
                AqiLevel.UNHEALTHY_SENSITIVE -> AqiColors(0xFFFF9933, 0xFF662E00)
                AqiLevel.UNHEALTHY -> AqiColors(0xFFCC0033, 0xFFFFF2F5)
                AqiLevel.VERY_UNHEALTHY -> AqiColors(0xFF660099, 0xFFF9F2FF)
                AqiLevel.HAZARDOUS -> AqiColors(0xFF7E0023, 0xFFFFF2F4)
                AqiLevel.UNKNOWN -> AqiColors(0xFF9E9E9E, 0xFFFFFFFF)
            }

            AqiColorPalette.SOFT_GRAY -> when (level) {
                AqiLevel.MODERATE -> AqiColors(0xFFFFDE33, 0xFF424242)
                AqiLevel.UNHEALTHY_SENSITIVE -> AqiColors(0xFFFF9933, 0xFF424242)
                else -> AqiColors(level.colorArgb, 0xFFFFFFFF)
            }

            AqiColorPalette.UNIFORM_WHITE -> when (level) {
                AqiLevel.MODERATE -> AqiColors(0xFFDAA510, 0xFFFFFFFF)
                AqiLevel.UNHEALTHY_SENSITIVE -> AqiColors(0xFFE67E22, 0xFFFFFFFF)
                else -> AqiColors(level.colorArgb, 0xFFFFFFFF)
            }
        }
    }
}
