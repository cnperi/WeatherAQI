package com.weatheraqi.app.data.model

enum class WeatherConditionKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDER
}

object StationNameFormatter {

    private val parenRegex = Regex("""[（(]([^()（）]+)[)）]""")

    fun containsChinese(text: String): Boolean {
        return text.any { isCjk(it) }
    }

    /**
     * Rules:
     * - Chinese mode: if a Chinese name exists (e.g. inside parentheses like
     *   "Vocational College, Dongying (东营职业学院)"), show the Chinese name directly;
     *   if no Chinese exists, show the English name.
     * - English mode: show English only (strip Chinese parenthesized segments / Chinese tokens).
     *   If the station has no Latin characters at all (pure Chinese), fall back to trimmed raw name.
     */
    fun formatStationName(rawName: String, isEnglish: Boolean): String {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return trimmed

        if (!isEnglish) {
            if (!containsChinese(trimmed)) return trimmed

            val parenChinese = parenRegex.findAll(trimmed)
                .map { it.groupValues[1].trim() }
                .filter { containsChinese(it) }
                .toList()
            if (parenChinese.isNotEmpty()) {
                return parenChinese.joinToString(" · ")
            }

            // No parenthesized Chinese; check if mixed inline without parentheses
            val withoutParen = parenRegex.replace(trimmed, " ").trim()
            val hasLatin = withoutParen.any { it in 'A'..'Z' || it in 'a'..'z' }
            if (!hasLatin) return trimmed

            val chineseTokens = withoutParen
                .split(',', '，', ';', '；', '/', '|')
                .map { it.trim() }
                .filter { containsChinese(it) }
            if (chineseTokens.isNotEmpty()) {
                return chineseTokens.joinToString(" · ")
            }
            return trimmed
        } else {
            // English mode: remove any parenthesized segment containing Chinese
            val strippedParens = parenRegex.replace(trimmed) { match ->
                if (containsChinese(match.groupValues[1])) "" else match.value
            }
            val cleaned = strippedParens
                .filterNot { isCjk(it) }
                .replace(Regex("""\s{2,}"""), " ")
                .replace(Regex("""\s*([,;/|])\s*"""), "$1 ")
                .trim(' ', ',', '，', ';', '；', '-', '·', '/', '|')
                .trim()

            val hasLatinOrDigit = cleaned.any { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' }
            return if (hasLatinOrDigit) cleaned else trimmed
        }
    }

    fun formatShortStationName(rawName: String, isEnglish: Boolean): String {
        val localized = formatStationName(rawName, isEnglish)
        if (localized.isEmpty()) return if (isEnglish) "Unknown" else "未知"

        val parts = localized
            .split(',', '，', '·')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (parts.isEmpty()) return localized

        return if (isEnglish && parts.size >= 2 && parts[0].length > 12) {
            // For English compact spaces like 1x1 widget, prefer city token if first segment is long
            // e.g. "Vocational College, Dongying" -> "Dongying"
            parts[1]
        } else {
            parts[0]
        }
    }

    fun formatWindDirection(degrees: Double?, isEnglish: Boolean): String? {
        val deg = degrees ?: return null
        val normalized = ((deg % 360.0) + 360.0) % 360.0
        val index = (((normalized + 22.5) / 45.0).toInt()) % 8
        return if (isEnglish) {
            when (index) {
                0 -> "N"
                1 -> "NE"
                2 -> "E"
                3 -> "SE"
                4 -> "S"
                5 -> "SW"
                6 -> "W"
                else -> "NW"
            }
        } else {
            when (index) {
                0 -> "北风"
                1 -> "东北风"
                2 -> "东风"
                3 -> "东南风"
                4 -> "南风"
                5 -> "西南风"
                6 -> "西风"
                else -> "西北风"
            }
        }
    }

    fun classifyWeatherCode(code: Int?): WeatherConditionKind {
        return when (code) {
            0 -> WeatherConditionKind.CLEAR
            1, 2 -> WeatherConditionKind.PARTLY_CLOUDY
            3 -> WeatherConditionKind.CLOUDY
            45, 48 -> WeatherConditionKind.FOG
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherConditionKind.RAIN
            71, 73, 75, 77, 85, 86 -> WeatherConditionKind.SNOW
            95, 96, 99 -> WeatherConditionKind.THUNDER
            else -> WeatherConditionKind.PARTLY_CLOUDY
        }
    }

    fun formatWeatherCode(code: Int?, isEnglish: Boolean): String? {
        if (code == null) return null
        return when (classifyWeatherCode(code)) {
            WeatherConditionKind.CLEAR -> if (isEnglish) "Clear" else "晴"
            WeatherConditionKind.PARTLY_CLOUDY -> if (isEnglish) "Partly Cloudy" else "多云"
            WeatherConditionKind.CLOUDY -> if (isEnglish) "Overcast" else "阴"
            WeatherConditionKind.FOG -> if (isEnglish) "Foggy" else "雾"
            WeatherConditionKind.RAIN -> if (isEnglish) "Rainy" else "雨"
            WeatherConditionKind.SNOW -> if (isEnglish) "Snowy" else "雪"
            WeatherConditionKind.THUNDER -> if (isEnglish) "Storm" else "雷暴"
        }
    }

    private fun isCjk(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x4E00..0x9FFF) ||
            (code in 0x3400..0x4DBF) ||
            (code in 0xF900..0xFAFF)
    }
}
