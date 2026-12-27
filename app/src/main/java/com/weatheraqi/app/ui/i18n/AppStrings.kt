package com.weatheraqi.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.weatheraqi.app.data.model.AppLanguage
import com.weatheraqi.app.data.model.AppThemeMode
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.data.model.RefreshInterval
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.data.model.WidgetVisualStyle
import com.weatheraqi.app.ui.AppTab
import com.weatheraqi.app.ui.LocationSource
import java.util.Locale

data class AppStrings(
    val isEnglish: Boolean,
    val tabHome: String,
    val tabFavorites: String,
    val tabSettings: String,
    val currentLocation: String,
    val currentLocationAuto: String,
    val currentLocationAutoSubtitle: String,
    val currentLocationTag: String,
    val stationPrefix: String,
    val loadingRealtime: String,
    val noAqiData: String,
    val reload: String,
    val searchCity: String,
    val retry: String,
    val favorite: String,
    val unfavorite: String,
    val refresh: String,
    val close: String,
    val clear: String,
    val deleteFavorite: String,
    val locationBannerText: String,
    val enableLocation: String,
    val aqiTitlePrefix: String,
    val dominantPollutantLabel: String,
    val observedAtLabel: String,
    val pollutantsTitleSuffix: String,
    val pollutantsTitlePrefix: String,
    val dominantShortBadge: String,
    val weatherTitle: String,
    val temperatureLabel: String,
    val humidityLabel: String,
    val windLabel: String,
    val pressureLabel: String,
    val realtimeWeatherLabel: String,
    val forecastTitlePrefix: String,
    val chartBar: String,
    val chartLine: String,
    val todayLabel: String,
    val yesterdayLabel: String,
    val forecastAvg: String,
    val forecastMin: String,
    val forecastMax: String,
    val forecastTapHintBar: String,
    val forecastTapHintLine: String,
    val favoritesTitle: String,
    val modeList: String,
    val modeMap: String,
    val searchPlaceholder: String,
    val searchButton: String,
    val searchResultsPrefix: String,
    val backToFavorites: String,
    val noSearchMatch: String,
    val savedStationsPrefix: String,
    val emptyFavoritesTitle: String,
    val emptyFavoritesBody: String,
    val activeHomeBadge: String,
    val updatedAtPrefix: String,
    val mapNoCoordHint: String,
    val mapMissingCoordHint: (Int) -> String,
    val mapFitAll: String,
    val mapRefreshAll: String,
    val mapRefreshing: String,
    val mapViewDetails: String,
    val settingsTitle: String,
    val secThemeTitle: String,
    val secThemeSubtitle: String,
    val secLanguageTitle: String,
    val secLanguageSubtitle: String,
    val secRefreshTitle: String,
    val secRefreshDesc: String,
    val secRefreshNote: String,
    val secRefreshSummary: (String) -> String,
    val secWidgetTitle: String,
    val widgetVisualStyleHeader: String,
    val widgetScrimDensityHeader: String,
    val widgetCornerStyleHeader: String,
    val widgetTextWeightHeader: String,
    val widgetPaletteHeader: String,
    val secUnitTitle: String,
    val secStandardTitle: String,
    val standardUsDesc: String,
    val standardCnDesc: String,
    val secTokenTitle: String,
    val tokenCustomSummary: String,
    val tokenBuiltInSummary: String,
    val tokenUnsetSummary: String,
    val tokenStatusCustom: String,
    val tokenStatusBuiltIn: String,
    val tokenStatusUnset: String,
    val tokenInputLabel: String,
    val tokenInputPlaceholder: String,
    val tokenSaveButton: String,
    val tokenClearButton: String,
    val tokenApplyLink: String,
    val secAboutTitle: String,
    val secAboutSummary: (String) -> String,
    val secAboutBody: String,
    val currentStationInstitutions: (String) -> String,
    val widgetPending: String,
    val widgetUpdated: String,
    val widgetTapHint: String,
    val widgetDominantPrefix: String,
    val widgetHumidityPrefix: String,
    val quickSwitchHint: String
) {
    fun tabLabel(tab: AppTab): String = when (tab) {
        AppTab.HOME -> tabHome
        AppTab.FAVORITES -> tabFavorites
        AppTab.SETTINGS -> tabSettings
    }

    fun locationSourceLabel(source: LocationSource): String = if (isEnglish) {
        when (source) {
            LocationSource.GPS_DEVICE -> "GPS"
            LocationSource.GPS_CACHED -> "GPS (Cached)"
            LocationSource.IP_FALLBACK -> "IP Location"
            LocationSource.STATION -> "Selected Station"
        }
    } else {
        source.label
    }

    fun aqiLevelLabel(level: AqiLevel): String = if (isEnglish) {
        when (level) {
            AqiLevel.GOOD -> "Good"
            AqiLevel.MODERATE -> "Moderate"
            AqiLevel.UNHEALTHY_SENSITIVE -> "Sensitive"
            AqiLevel.UNHEALTHY -> "Unhealthy"
            AqiLevel.VERY_UNHEALTHY -> "Very Unhealthy"
            AqiLevel.HAZARDOUS -> "Hazardous"
            AqiLevel.UNKNOWN -> "N/A"
        }
    } else {
        level.label
    }

    fun aqiLevelAdvice(level: AqiLevel): String = if (isEnglish) {
        when (level) {
            AqiLevel.GOOD -> "Air quality is satisfactory with little or no risk."
            AqiLevel.MODERATE -> "Air quality is acceptable for normal outdoor activities."
            AqiLevel.UNHEALTHY_SENSITIVE -> "Sensitive groups should reduce prolonged outdoor exertion."
            AqiLevel.UNHEALTHY -> "Everyone may begin to experience health effects."
            AqiLevel.VERY_UNHEALTHY -> "Health alert: avoid prolonged outdoor activities."
            AqiLevel.HAZARDOUS -> "Health warning: stay indoors and keep windows closed."
            AqiLevel.UNKNOWN -> "No valid air quality data available right now."
        }
    } else {
        when (level) {
            AqiLevel.GOOD -> "空气质量令人满意，基本无空气污染。"
            AqiLevel.MODERATE -> "空气质量可接受，适合正常户外活动。"
            AqiLevel.UNHEALTHY_SENSITIVE -> "敏感人群建议减少长时间户外活动。"
            AqiLevel.UNHEALTHY -> "空气质量不健康，建议减少户外运动。"
            AqiLevel.VERY_UNHEALTHY -> "重度污染，请尽量避免户外活动。"
            AqiLevel.HAZARDOUS -> "严重污染，请留在室内并关闭门窗。"
            AqiLevel.UNKNOWN -> "暂无有效监测数据。"
        }
    }

    fun standardShort(std: AqiStandard): String = if (isEnglish) {
        when (std) {
            AqiStandard.US_EPA -> "US"
            AqiStandard.CN_HJ633 -> "CN"
        }
    } else {
        std.shortLabel
    }

    fun standardFull(std: AqiStandard): String = if (isEnglish) {
        when (std) {
            AqiStandard.US_EPA -> "US EPA Standard"
            AqiStandard.CN_HJ633 -> "China Standard (HJ 633)"
        }
    } else {
        std.fullLabel
    }

    fun themeLabel(mode: AppThemeMode): String = if (isEnglish) {
        when (mode) {
            AppThemeMode.SYSTEM -> "Follow System (Recommended)"
            AppThemeMode.LIGHT -> "Airy Light"
            AppThemeMode.DARK -> "Deep Night Glass"
        }
    } else {
        mode.label
    }

    fun themeDesc(mode: AppThemeMode): String = if (isEnglish) {
        when (mode) {
            AppThemeMode.SYSTEM -> "Automatically follow device light/dark setting"
            AppThemeMode.LIGHT -> "Ice-blue gradient backdrop with crisp white cards"
            AppThemeMode.DARK -> "Deep indigo night sky with frosted glass cards"
        }
    } else {
        mode.description
    }

    fun languageLabel(lang: AppLanguage): String = if (isEnglish) {
        when (lang) {
            AppLanguage.SYSTEM -> "Follow System (Recommended)"
            AppLanguage.ZH -> "简体中文 (Chinese)"
            AppLanguage.EN -> "English"
        }
    } else {
        lang.label
    }

    fun languageDesc(lang: AppLanguage): String = if (isEnglish) {
        when (lang) {
            AppLanguage.SYSTEM -> "Match device system language automatically"
            AppLanguage.ZH -> "Chinese UI; prefer Chinese station names"
            AppLanguage.EN -> "English UI; show English station names only"
        }
    } else {
        lang.description
    }

    fun refreshLabel(interval: RefreshInterval): String = if (isEnglish) {
        when (interval) {
            RefreshInterval.MIN_15 -> "15 min"
            RefreshInterval.MIN_30 -> "30 min"
            RefreshInterval.HOUR_1 -> "1 hour"
            RefreshInterval.HOUR_2 -> "2 hours"
            RefreshInterval.HOUR_3 -> "3 hours"
            RefreshInterval.HOUR_6 -> "6 hours"
        }
    } else {
        interval.label
    }

    fun widgetVisualStyleLabel(style: WidgetVisualStyle): String = if (isEnglish) {
        when (style) {
            WidgetVisualStyle.WEATHER_SCENIC -> "Weather Scenic Scrim (Recommended)"
            WidgetVisualStyle.THEMED -> "Light / Dark Theme Card"
            WidgetVisualStyle.CLASSIC_SOLID -> "Classic Solid Color"
        }
    } else {
        style.label
    }

    fun widgetVisualStyleDesc(style: WidgetVisualStyle): String = if (isEnglish) {
        when (style) {
            WidgetVisualStyle.WEATHER_SCENIC -> "Wallpaper-harmonized dark glass over real-time weather with colored AQI digits"
            WidgetVisualStyle.THEMED -> "Clean white or deep night glass card following app theme"
            WidgetVisualStyle.CLASSIC_SOLID -> "Full AQI-colored background with selectable text palette"
        }
    } else {
        style.description
    }

    fun scrimDensityLabel(density: WidgetScrimDensity): String = if (isEnglish) {
        when (density) {
            WidgetScrimDensity.LIGHT -> "Soft"
            WidgetScrimDensity.MEDIUM -> "Balanced"
            WidgetScrimDensity.DEEP -> "Deep"
        }
    } else {
        density.label
    }

    fun cornerStyleLabel(style: WidgetCornerStyle): String = if (isEnglish) {
        when (style) {
            WidgetCornerStyle.LARGE -> "Large Corner"
            WidgetCornerStyle.SMALL -> "Small Corner"
        }
    } else {
        style.label
    }

    fun cornerStyleDesc(style: WidgetCornerStyle): String = if (isEnglish) {
        when (style) {
            WidgetCornerStyle.LARGE -> "Safe edge padding for Samsung One UI large-radius widgets"
            WidgetCornerStyle.SMALL -> "Compact full-bleed padding for standard Android launchers"
        }
    } else {
        style.description
    }

    fun textWeightLabel(weight: AqiTextWeight): String = if (isEnglish) {
        when (weight) {
            AqiTextWeight.REGULAR -> "Regular"
            AqiTextWeight.BOLD -> "Bold"
        }
    } else {
        weight.label
    }

    fun paletteLabel(palette: AqiColorPalette): String = if (isEnglish) {
        when (palette) {
            AqiColorPalette.TONAL -> "Tonal Harmony (Recommended)"
            AqiColorPalette.SOFT_GRAY -> "Soft Charcoal Contrast"
            AqiColorPalette.UNIFORM_WHITE -> "Uniform White"
        }
    } else {
        palette.label
    }

    fun paletteDesc(palette: AqiColorPalette): String = if (isEnglish) {
        when (palette) {
            AqiColorPalette.TONAL -> "Deep caramel/amber text on warm yellow & orange tiles"
            AqiColorPalette.SOFT_GRAY -> "Soft dark gray #424242 on light yellow & orange tiles"
            AqiColorPalette.UNIFORM_WHITE -> "White text across all levels with slightly deeper yellow/orange"
        }
    } else {
        palette.description
    }

    fun unitLabel(unit: MeasurementUnit): String = if (isEnglish) {
        when (unit) {
            MeasurementUnit.METRIC -> "Metric"
            MeasurementUnit.IMPERIAL -> "Imperial"
        }
    } else {
        unit.label
    }

    fun unitSummary(unit: MeasurementUnit): String = if (isEnglish) {
        when (unit) {
            MeasurementUnit.METRIC -> "°C · m/s · hPa"
            MeasurementUnit.IMPERIAL -> "°F · mph · inHg"
        }
    } else {
        unit.summary
    }

    fun weatherSourceLabel(source: String?): String {
        if (source.isNullOrBlank()) return weatherTitle
        return if (isEnglish) {
            val normalized = if (source.contains("WAQI", ignoreCase = true)) "WAQI Station" else source
            "$weatherTitle · $normalized"
        } else {
            "$weatherTitle · $source"
        }
    }
}

val ZhAppStrings = AppStrings(
    isEnglish = false,
    tabHome = "首页",
    tabFavorites = "收藏",
    tabSettings = "设置",
    currentLocation = "当前位置",
    currentLocationAuto = "当前位置（自动定位）",
    currentLocationAutoSubtitle = "优先使用手机定位，未授权时自动回退 IP",
    currentLocationTag = "当前",
    stationPrefix = "站点 #",
    loadingRealtime = "正在获取实时空气质量...",
    noAqiData = "暂无空气质量数据",
    reload = "重新加载",
    searchCity = "搜索城市",
    retry = "重试",
    favorite = "收藏站点",
    unfavorite = "取消收藏",
    refresh = "刷新",
    close = "关闭",
    clear = "清除",
    deleteFavorite = "删除收藏",
    locationBannerText = "当前使用 IP 定位，授权手机定位可匹配最近监测站",
    enableLocation = "开启定位",
    aqiTitlePrefix = "空气质量指数",
    dominantPollutantLabel = "主要污染物",
    observedAtLabel = "观测",
    pollutantsTitlePrefix = "分项污染物",
    pollutantsTitleSuffix = "分项指数",
    dominantShortBadge = "主",
    weatherTitle = "气象观测",
    temperatureLabel = "温度",
    humidityLabel = "湿度",
    windLabel = "风速",
    pressureLabel = "大气压",
    realtimeWeatherLabel = "实时天气",
    forecastTitlePrefix = "未来几日预报",
    chartBar = "柱状",
    chartLine = "折线",
    todayLabel = "今天",
    yesterdayLabel = "昨天",
    forecastAvg = "均值",
    forecastMin = "最低",
    forecastMax = "最高",
    forecastTapHintBar = "点击日期查看详情（深柱=均值 · 浅柱=最高）",
    forecastTapHintLine = "点击日期查看详情（实线=均值 · 阴影=最低至最高）",
    favoritesTitle = "收藏",
    modeList = "列表",
    modeMap = "地图",
    searchPlaceholder = "搜索全球城市 / 监测站...",
    searchButton = "搜索",
    searchResultsPrefix = "搜索结果",
    backToFavorites = "返回收藏列表",
    noSearchMatch = "未找到匹配的监测站点，可以尝试英文名或拼音关键词。",
    savedStationsPrefix = "已收藏站点",
    emptyFavoritesTitle = "还没有收藏任何城市",
    emptyFavoritesBody = "在上方搜索框输入城市名（如 上海、Beijing、Tokyo）即可搜索并点心形加入收藏，随后在列表或地图中查看。",
    activeHomeBadge = "当前首页",
    updatedAtPrefix = "更新于 ",
    mapNoCoordHint = "暂无带坐标的站点，请收藏城市或刷新首页",
    mapMissingCoordHint = { n -> "有 $n 个旧收藏缺少坐标，点「刷新全部」自动补全" },
    mapFitAll = "全部居中",
    mapRefreshAll = "刷新全部",
    mapRefreshing = "刷新中...",
    mapViewDetails = "切到首页查看详情",
    settingsTitle = "设置",
    secThemeTitle = "外观主题",
    secThemeSubtitle = "首页、收藏页、地图与设置全站联动",
    secLanguageTitle = "应用语言 / Language",
    secLanguageSubtitle = "切换界面语言与监测站中英文显示规则",
    secRefreshTitle = "后台自动刷新间隔",
    secRefreshDesc = "控制桌面小组件与后台缓存自动更新周期（修改后立即生效）。",
    secRefreshNote = "注：Android 系统最小后台间隔为 15 分钟；开启省电限制时系统触发可能略有延迟。",
    secRefreshSummary = { lbl -> "每 $lbl" },
    secWidgetTitle = "桌面小组件与配色样式",
    widgetVisualStyleHeader = "小组件视觉风格",
    widgetScrimDensityHeader = "实况蒙版浓度",
    widgetCornerStyleHeader = "小组件圆角样式",
    widgetTextWeightHeader = "AQI 数值字重",
    widgetPaletteHeader = "经典实底文字配色方案",
    secUnitTitle = "计量单位",
    secStandardTitle = "空气质量评价标准",
    standardUsDesc = "直接使用 WAQI 接口原始 US EPA 指数",
    standardCnDesc = "由 PM2.5 / PM10 等效浓度按中国国标 HJ 633-2012 换算",
    secTokenTitle = "WAQI API Token",
    tokenCustomSummary = "自定义 Token",
    tokenBuiltInSummary = "安装包内置 Token",
    tokenUnsetSummary = "未配置",
    tokenStatusCustom = "当前状态：使用你填写的自定义 Token",
    tokenStatusBuiltIn = "当前状态：使用安装包内置 Token",
    tokenStatusUnset = "当前状态：未配置 Token（请填写下方输入框）",
    tokenInputLabel = "自定义 WAQI Token（可选）",
    tokenInputPlaceholder = "粘贴从 aqicn.org 申请的免费 Token",
    tokenSaveButton = "保存 Token",
    tokenClearButton = "清除自定义",
    tokenApplyLink = "免费申请地址：aqicn.org/data-platform/token",
    secAboutTitle = "数据来源署名与说明",
    secAboutSummary = { ver -> "WAQI · Open-Meteo · Natural Earth · v$ver" },
    secAboutBody = "空气质量数据由 WAQI / AQICN 官方接口提供，实时室外气象由 Open-Meteo（CC BY 4.0）提供，离线矢量地图底图采用 Natural Earth 1:10m 公有领域地理数据；本应用仅用于个人非商业学习与自用。",
    currentStationInstitutions = { name -> "当前监测站（$name）数据机构：" },
    widgetPending = "待刷新",
    widgetUpdated = "已更新",
    widgetTapHint = "点击刷新或打开 App",
    widgetDominantPrefix = "主污 ",
    widgetHumidityPrefix = "湿度 ",
    quickSwitchHint = "快捷切换城市"
)

val EnAppStrings = AppStrings(
    isEnglish = true,
    tabHome = "Home",
    tabFavorites = "Favorites",
    tabSettings = "Settings",
    currentLocation = "Current Location",
    currentLocationAuto = "Current Location (Auto)",
    currentLocationAutoSubtitle = "Uses device GPS first, falls back to IP location",
    currentLocationTag = "Here",
    stationPrefix = "Station #",
    loadingRealtime = "Fetching real-time air quality...",
    noAqiData = "No air quality data available",
    reload = "Reload",
    searchCity = "Search Cities",
    retry = "Retry",
    favorite = "Add Favorite",
    unfavorite = "Remove Favorite",
    refresh = "Refresh",
    close = "Close",
    clear = "Clear",
    deleteFavorite = "Delete Favorite",
    locationBannerText = "Using IP location. Grant location permission for the nearest station.",
    enableLocation = "Enable",
    aqiTitlePrefix = "Air Quality Index",
    dominantPollutantLabel = "Dominant",
    observedAtLabel = "Updated",
    pollutantsTitlePrefix = "Pollutants",
    pollutantsTitleSuffix = "Sub-Index",
    dominantShortBadge = "Top",
    weatherTitle = "Weather",
    temperatureLabel = "Temp",
    humidityLabel = "Humidity",
    windLabel = "Wind",
    pressureLabel = "Pressure",
    realtimeWeatherLabel = "Condition",
    forecastTitlePrefix = "Daily Forecast",
    chartBar = "Bar",
    chartLine = "Line",
    todayLabel = "Today",
    yesterdayLabel = "Yesterday",
    forecastAvg = "Avg",
    forecastMin = "Min",
    forecastMax = "Max",
    forecastTapHintBar = "Tap a date for details (Solid = Avg · Light = Max)",
    forecastTapHintLine = "Tap a date for details (Line = Avg · Band = Min–Max)",
    favoritesTitle = "Favorites",
    modeList = "List",
    modeMap = "Map",
    searchPlaceholder = "Search global cities / stations...",
    searchButton = "Search",
    searchResultsPrefix = "Results",
    backToFavorites = "Back to Favorites",
    noSearchMatch = "No matching monitoring stations found. Try another keyword.",
    savedStationsPrefix = "Saved Stations",
    emptyFavoritesTitle = "No favorite cities yet",
    emptyFavoritesBody = "Search for a city above (e.g. Beijing, Shanghai, Tokyo) and tap the heart icon to save it here or view on the map.",
    activeHomeBadge = "Active",
    updatedAtPrefix = "Updated ",
    mapNoCoordHint = "No geocoded stations yet. Save a city or refresh Home.",
    mapMissingCoordHint = { n -> "$n saved station(s) lack coordinates. Tap Refresh All." },
    mapFitAll = "Fit All",
    mapRefreshAll = "Refresh All",
    mapRefreshing = "Refreshing...",
    mapViewDetails = "View on Home",
    settingsTitle = "Settings",
    secThemeTitle = "Appearance Theme",
    secThemeSubtitle = "Synced across Home, Favorites, Map, and Settings",
    secLanguageTitle = "App Language",
    secLanguageSubtitle = "Switch UI language and station name formatting",
    secRefreshTitle = "Background Refresh Interval",
    secRefreshDesc = "Controls periodic widget & cache sync (takes effect immediately).",
    secRefreshNote = "Note: Android minimum periodic interval is 15 min; battery saver may delay triggers.",
    secRefreshSummary = { lbl -> "Every $lbl" },
    secWidgetTitle = "Widgets & Color Style",
    widgetVisualStyleHeader = "Widget Visual Style",
    widgetScrimDensityHeader = "Scenic Scrim Density",
    widgetCornerStyleHeader = "Widget Corner Style",
    widgetTextWeightHeader = "AQI Number Weight",
    widgetPaletteHeader = "Classic Solid Text Palette",
    secUnitTitle = "Measurement Units",
    secStandardTitle = "AQI Standard",
    standardUsDesc = "Uses raw US EPA AQI values directly from WAQI API",
    standardCnDesc = "Converts PM2.5 / PM10 concentrations to China HJ 633-2012",
    secTokenTitle = "WAQI API Token",
    tokenCustomSummary = "Custom Token",
    tokenBuiltInSummary = "Built-in Token",
    tokenUnsetSummary = "Not Set",
    tokenStatusCustom = "Active: Custom Token configured by you",
    tokenStatusBuiltIn = "Active: Built-in APK Token",
    tokenStatusUnset = "Active: No token set (enter below)",
    tokenInputLabel = "Custom WAQI Token (Optional)",
    tokenInputPlaceholder = "Paste free token from aqicn.org",
    tokenSaveButton = "Save Token",
    tokenClearButton = "Clear Custom",
    tokenApplyLink = "Get a free token: aqicn.org/data-platform/token",
    secAboutTitle = "Data Attributions & About",
    secAboutSummary = { ver -> "WAQI · Open-Meteo · Natural Earth · v$ver" },
    secAboutBody = "Air quality data is provided by WAQI / AQICN, outdoor weather by Open-Meteo (CC BY 4.0), and offline vector map geography by Natural Earth 1:10m (Public Domain) for personal non-commercial use.",
    currentStationInstitutions = { name -> "Monitoring agencies for $name:" },
    widgetPending = "Pending",
    widgetUpdated = "Updated",
    widgetTapHint = "Tap to refresh or open app",
    widgetDominantPrefix = "Dom ",
    widgetHumidityPrefix = "Hum ",
    quickSwitchHint = "Quick Switch City"
)

fun appStringsFor(
    language: AppLanguage,
    systemLocale: Locale = Locale.getDefault()
): AppStrings = if (language.resolveIsEnglish(systemLocale)) EnAppStrings else ZhAppStrings

val LocalAppStrings = staticCompositionLocalOf { ZhAppStrings }
