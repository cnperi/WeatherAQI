package com.weatheraqi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weatheraqi.app.data.model.AirQualityFeed
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.data.model.PollutantMetrics
import com.weatheraqi.app.data.model.StationNameFormatter
import com.weatheraqi.app.data.model.WeatherMetrics
import com.weatheraqi.app.data.model.WeatherUnitConverter
import com.weatheraqi.app.ui.LocationSource
import com.weatheraqi.app.ui.WeatherAqiUiState
import com.weatheraqi.app.ui.components.AqiSpectrumBar
import com.weatheraqi.app.ui.components.ForecastMiniBarsAccent
import com.weatheraqi.app.ui.components.PollutantArcGauge
import com.weatheraqi.app.ui.components.PollutantVectorIcon
import com.weatheraqi.app.ui.components.WeatherConditionIcon
import com.weatheraqi.app.ui.components.WeatherMetricIcon
import com.weatheraqi.app.ui.components.aqiAccentColor
import com.weatheraqi.app.ui.components.aqiBadgeTextColor
import com.weatheraqi.app.ui.components.aqiPollutantArcColor
import com.weatheraqi.app.ui.formatMetricValue
import com.weatheraqi.app.ui.formatPollutantName
import com.weatheraqi.app.ui.i18n.LocalAppStrings
import com.weatheraqi.app.ui.theme.LocalWeatherAqiColors
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: WeatherAqiUiState,
    onRefresh: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectStation: (Int?) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onGoToSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayFeed = uiState.displayFeed
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    var cityMenuExpanded by remember { mutableStateOf(false) }

    val rawTitle = displayFeed?.stationName
        ?: if (uiState.selectedStationId == null) {
            strings.currentLocation
        } else {
            "${strings.stationPrefix}${uiState.selectedStationId}"
        }
    val formattedTitle = if (displayFeed != null) {
        StationNameFormatter.formatStationName(rawTitle, strings.isEnglish)
    } else {
        rawTitle
    }

    Column(modifier = modifier.fillMaxSize()) {
            // Custom styled Top Bar with City Quick-Switch Dropdown & Rounded Micro Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { cityMenuExpanded = true }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = formattedTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = strings.quickSwitchHint,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = cityMenuExpanded,
                        onDismissRequest = { cityMenuExpanded = false },
                        containerColor = ext.cardBg
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.currentLocationAuto,
                                        fontWeight = if (uiState.selectedStationId == null) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = if (uiState.selectedStationId == null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            },
                            onClick = {
                                cityMenuExpanded = false
                                onSelectStation(null)
                            }
                        )
                        if (uiState.favorites.isNotEmpty()) {
                            HorizontalDivider(color = ext.divider)
                        }
                        uiState.favorites.forEach { fav ->
                            val isSelected = uiState.selectedStationId == fav.stationId
                            val favAqi = resolveFavoriteDisplayAqi(
                                fav = fav,
                                standard = uiState.aqiStandard,
                                matchingFeedAqi = displayFeed?.takeIf { it.stationId == fav.stationId }?.aqi
                            )
                            val favLevel = AqiLevel.fromAqi(favAqi)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = StationNameFormatter.formatStationName(
                                                fav.name,
                                                strings.isEnglish
                                            ),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = aqiAccentColor(favLevel)
                                        ) {
                                            Text(
                                                text = favAqi?.toString() ?: "—",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = aqiBadgeTextColor(favLevel)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    cityMenuExpanded = false
                                    onSelectStation(fav.stationId)
                                }
                            )
                        }
                    }
                }

                if (displayFeed != null) {
                    TopActionIconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (uiState.isCurrentFeedFavorited) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                            contentDescription = if (uiState.isCurrentFeedFavorited) {
                                strings.unfavorite
                            } else {
                                strings.favorite
                            },
                            tint = if (uiState.isCurrentFeedFavorited) {
                                Color(0xFFEF4444)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                TopActionIconButton(
                    onClick = onRefresh,
                    enabled = !uiState.isLoadingHome
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = strings.refresh,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = uiState.isLoadingHome,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    displayFeed == null && uiState.isLoadingHome -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = strings.loadingRealtime,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    displayFeed == null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (uiState.selectedStationId == null && uiState.needsLocationPermission) {
                                LocationPermissionBanner(onRequestPermission = onRequestLocationPermission)
                            }
                            if (uiState.homeError != null) {
                                ErrorBanner(message = uiState.homeError, onRetry = onRefresh)
                            } else {
                                Text(
                                    text = strings.noAqiData,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(onClick = onRefresh) {
                                    Text(strings.reload)
                                }
                                OutlinedButton(onClick = onGoToSearch) {
                                    Text(strings.searchCity)
                                }
                            }
                        }
                    }

                    else -> {
                        HomeFeedContent(
                            feed = displayFeed,
                            aqiStandard = uiState.aqiStandard,
                            measurementUnit = uiState.measurementUnit,
                            palette = uiState.aqiColorPalette,
                            aqiTextWeight = uiState.aqiTextWeight,
                            locationSource = uiState.locationSource,
                            showLocationBanner = uiState.selectedStationId == null && uiState.needsLocationPermission,
                            errorMessage = uiState.homeError,
                            onOpenSettings = onOpenSettings,
                            onRequestLocationPermission = onRequestLocationPermission,
                            onRetry = onRefresh
                        )
                    }
                }
            }
        }
}

@Composable
private fun TopActionIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val ext = LocalWeatherAqiColors.current
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = ext.topButtonBg,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = if (ext.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun HomeFeedContent(
    feed: AirQualityFeed,
    aqiStandard: AqiStandard,
    measurementUnit: MeasurementUnit,
    palette: AqiColorPalette,
    aqiTextWeight: AqiTextWeight,
    locationSource: LocationSource,
    showLocationBanner: Boolean,
    errorMessage: String?,
    onOpenSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (errorMessage != null) {
            item(key = "error") {
                ErrorBanner(message = errorMessage, onRetry = onRetry)
            }
        }

        if (showLocationBanner) {
            item(key = "location_banner") {
                LocationPermissionBanner(onRequestPermission = onRequestLocationPermission)
            }
        }

        item(key = "hero") {
            AqiHeroCard(
                feed = feed,
                aqiStandard = aqiStandard,
                aqiTextWeight = aqiTextWeight,
                locationSource = locationSource,
                onOpenSettings = onOpenSettings
            )
        }

        val pollutantItems = buildPollutantItems(feed.pollutants)
        if (pollutantItems.isNotEmpty()) {
            item(key = "pollutants") {
                PollutantGridCard(
                    aqiStandard = aqiStandard,
                    dominantPollutant = feed.dominantPollutant,
                    items = pollutantItems
                )
            }
        }

        if (hasAnyWeatherData(feed.weather)) {
            item(key = "weather") {
                WeatherObservatoryCard(
                    weather = feed.weather,
                    unit = measurementUnit
                )
            }
        }

        if (!feed.forecast.isEmpty) {
            item(key = "forecast") {
                ForecastChartCard(
                    forecast = feed.forecast,
                    aqiStandard = aqiStandard,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun LocationPermissionBanner(
    onRequestPermission: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardBg),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = strings.locationBannerText,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(onClick = onRequestPermission) {
                Text(strings.enableLocation, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AqiHeroCard(
    feed: AirQualityFeed,
    aqiStandard: AqiStandard,
    aqiTextWeight: AqiTextWeight,
    locationSource: LocationSource,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    val level = feed.level
    val badgeBg = aqiAccentColor(level)
    val badgeFg = aqiBadgeTextColor(level)
    val numberWeight = if (aqiTextWeight == AqiTextWeight.BOLD) FontWeight.Bold else FontWeight.Medium

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ext.cardBg,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = if (ext.isDark) 0.dp else 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (!ext.isDark) {
                        val skyGlow = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFB5D8FF).copy(alpha = 0.55f),
                                Color(0xFFDCEBFF).copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.20f),
                            radius = size.width * 0.55f
                        )
                        drawRect(brush = skyGlow)
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.aqiTitlePrefix} (AQI · ${strings.standardShort(aqiStandard)})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onOpenSettings)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.pillBg,
                        modifier = Modifier.clickable(onClick = onOpenSettings)
                    ) {
                        Text(
                            text = strings.locationSourceLabel(locationSource),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = feed.aqi?.toString() ?: "—",
                            fontSize = 56.sp,
                            lineHeight = 60.sp,
                            fontWeight = numberWeight,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg
                        ) {
                            Text(
                                text = strings.aqiLevelLabel(level),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg
                            )
                        }
                    }

                    if (ext.isDark) {
                        ForecastMiniBarsAccent(forecast = feed.forecast)
                    } else {
                        WeatherConditionIcon(
                            kind = StationNameFormatter.classifyWeatherCode(feed.weather.weatherCode)
                        )
                    }
                }

                Text(
                    text = strings.aqiLevelAdvice(level),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AqiSpectrumBar(aqi = feed.aqi)

                HorizontalDivider(color = ext.divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${strings.dominantPollutantLabel}:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.pillBg
                        ) {
                            Text(
                                text = formatPollutantName(feed.dominantPollutant),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!feed.observedAt.isNullOrBlank()) {
                        VerticalDivider(
                            modifier = Modifier.height(14.dp),
                            color = ext.divider
                        )
                        Text(
                            text = "${strings.observedAtLabel}: ${formatCompactObservedAt(feed.observedAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactObservedAt(observedAt: String): String {
    val trimmed = observedAt.trim()
    return if (trimmed.length >= 16 && trimmed[4] == '-' && trimmed[10] == ' ') {
        trimmed.substring(5, 16)
    } else {
        trimmed
    }
}

private data class PollutantDisplayItem(
    val key: String,
    val label: String,
    val rawValue: Double
)

private fun buildPollutantItems(metrics: PollutantMetrics): List<PollutantDisplayItem> {
    return buildList {
        metrics.pm25?.let { add(PollutantDisplayItem("pm25", "PM2.5", it)) }
        metrics.pm10?.let { add(PollutantDisplayItem("pm10", "PM10", it)) }
        metrics.o3?.let { add(PollutantDisplayItem("o3", "O₃", it)) }
        metrics.no2?.let { add(PollutantDisplayItem("no2", "NO₂", it)) }
        metrics.so2?.let { add(PollutantDisplayItem("so2", "SO₂", it)) }
        metrics.co?.let { add(PollutantDisplayItem("co", "CO", it)) }
    }
}

private fun hasAnyWeatherData(weather: WeatherMetrics): Boolean {
    return weather.temperatureC != null ||
        weather.humidityPercent != null ||
        weather.windMs != null ||
        weather.pressureHpa != null
}

@Composable
private fun PollutantGridCard(
    aqiStandard: AqiStandard,
    dominantPollutant: String?,
    items: List<PollutantDisplayItem>
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ext.cardBg,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = if (ext.isDark) 0.dp else 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val stdShort = strings.standardShort(aqiStandard)
            Text(
                text = if (strings.isEnglish) {
                    "${strings.pollutantsTitlePrefix} ($stdShort ${strings.pollutantsTitleSuffix})"
                } else {
                    "${strings.pollutantsTitlePrefix}（$stdShort${strings.pollutantsTitleSuffix}）"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            val dominantBorderColor = Color(0xFFF59E0B)
            val dominantBadgeBg = if (ext.isDark) Color(0xFF443016) else Color(0xFFFEF3C7)
            val dominantBadgeFg = if (ext.isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
            val neutralIconTint = if (ext.isDark) Color(0xFF90A2C6) else Color(0xFF5A6A88)

            items.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        val level = AqiLevel.fromAqi(item.rawValue.roundToInt())
                        val arcColor = aqiPollutantArcColor(level, ext.isDark)
                        val isDominant = dominantPollutant?.equals(item.key, ignoreCase = true) == true
                        val tileBorder = if (isDominant) {
                            BorderStroke(1.6.dp, dominantBorderColor)
                        } else {
                            BorderStroke(1.dp, ext.cardBorder.copy(alpha = if (ext.isDark) 0.85f else 0.95f))
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(15.dp),
                            color = ext.innerSurface,
                            border = tileBorder
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        PollutantVectorIcon(
                                            kind = item.label,
                                            tint = if (isDominant) dominantBadgeFg else neutralIconTint,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }

                                    if (isDominant) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = dominantBadgeBg
                                        ) {
                                            Text(
                                                text = strings.dominantShortBadge,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                fontSize = 8.5.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = dominantBadgeFg,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                PollutantArcGauge(
                                    rawValue = item.rawValue,
                                    valueText = formatMetricValue(item.rawValue),
                                    levelText = strings.aqiLevelLabel(level),
                                    accentColor = arcColor
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherObservatoryCard(
    weather: WeatherMetrics,
    unit: MeasurementUnit
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    val iconTint = MaterialTheme.colorScheme.primary

    val tempText = weather.temperatureC?.let { c ->
        if (unit == MeasurementUnit.IMPERIAL) {
            "${formatMetricValue(WeatherUnitConverter.celsiusToFahrenheit(c))} °F"
        } else {
            "${formatMetricValue(c)} °C"
        }
    }
    val humText = weather.humidityPercent?.let { "${formatMetricValue(it)} %" }
    val windText = weather.windMs?.let { ms ->
        if (unit == MeasurementUnit.IMPERIAL) {
            "${formatMetricValue(WeatherUnitConverter.msToMph(ms))} mph"
        } else {
            "${formatMetricValue(ms)} m/s"
        }
    }
    val windDir = StationNameFormatter.formatWindDirection(weather.windDirectionDeg, strings.isEnglish)
    val pressureText = weather.pressureHpa?.let { hpa ->
        if (unit == MeasurementUnit.IMPERIAL) {
            "${String.format(Locale.ROOT, "%.2f", WeatherUnitConverter.hpaToInHg(hpa))} inHg"
        } else {
            "${formatMetricValue(hpa)} hPa"
        }
    }
    val weatherCondition = StationNameFormatter.formatWeatherCode(weather.weatherCode, strings.isEnglish)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ext.cardBg,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = if (ext.isDark) 0.dp else 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.weatherSourceLabel(weather.source),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WeatherMetricColumn(
                    iconKind = "temp",
                    tint = iconTint,
                    label = strings.temperatureLabel,
                    value = tempText ?: "—",
                    subValue = null,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(42.dp)
                        .padding(horizontal = 4.dp),
                    color = ext.divider
                )
                WeatherMetricColumn(
                    iconKind = "hum",
                    tint = iconTint,
                    label = strings.humidityLabel,
                    value = humText ?: "—",
                    subValue = null,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(42.dp)
                        .padding(horizontal = 4.dp),
                    color = ext.divider
                )
                WeatherMetricColumn(
                    iconKind = "wind",
                    tint = iconTint,
                    label = strings.windLabel,
                    value = windText ?: "—",
                    subValue = windDir,
                    modifier = Modifier.weight(1f)
                )
            }

            if (pressureText != null || weatherCondition != null) {
                HorizontalDivider(color = ext.divider)
                val footer = buildList {
                    if (pressureText != null) add("${strings.pressureLabel} $pressureText")
                    if (weatherCondition != null) add("${strings.realtimeWeatherLabel} $weatherCondition")
                }.joinToString("  ·  ")
                Text(
                    text = footer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeatherMetricColumn(
    iconKind: String,
    tint: Color,
    label: String,
    value: String,
    subValue: String?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WeatherMetricIcon(
            kind = iconKind,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subValue.isNullOrBlank()) {
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
