package com.weatheraqi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.DailyForecast
import com.weatheraqi.app.data.model.DailyForecastPoint
import com.weatheraqi.app.ui.components.aqiAccentColor
import com.weatheraqi.app.ui.i18n.LocalAppStrings
import com.weatheraqi.app.ui.theme.LocalWeatherAqiColors
import java.time.LocalDate
import kotlin.math.max

private enum class ForecastMetricTab(val label: String, val isAqiScale: Boolean) {
    PM25("PM2.5", true),
    PM10("PM10", true),
    O3("O₃", true),
    UVI("UVI", false)
}

private enum class ForecastChartMode {
    BAR,
    LINE
}

@Composable
fun ForecastChartCard(
    forecast: DailyForecast,
    aqiStandard: AqiStandard,
    @Suppress("UNUSED_PARAMETER") palette: AqiColorPalette,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current

    val availableTabs = remember(forecast) {
        buildList {
            if (forecast.pm25.isNotEmpty()) add(ForecastMetricTab.PM25)
            if (forecast.pm10.isNotEmpty()) add(ForecastMetricTab.PM10)
            if (forecast.o3.isNotEmpty()) add(ForecastMetricTab.O3)
            if (forecast.uvi.isNotEmpty()) add(ForecastMetricTab.UVI)
        }
    }
    if (availableTabs.isEmpty()) return

    var selectedMetric by remember(availableTabs) { mutableStateOf(availableTabs.first()) }
    val activeMetric = if (selectedMetric in availableTabs) selectedMetric else availableTabs.first()
    var chartMode by rememberSaveable { mutableStateOf(ForecastChartMode.BAR) }
    val today = remember { LocalDate.now() }

    val points: List<DailyForecastPoint> = remember(forecast, activeMetric, today) {
        val raw = when (activeMetric) {
            ForecastMetricTab.PM25 -> forecast.pm25
            ForecastMetricTab.PM10 -> forecast.pm10
            ForecastMetricTab.O3 -> forecast.o3
            ForecastMetricTab.UVI -> forecast.uvi
        }
        filterForecastPointsFromYesterday(raw, today)
    }
    if (points.isEmpty()) return

    val todayIndex = remember(points, today) {
        points.indexOfFirst { parseForecastLocalDate(it.day) == today }
    }
    var selectedIndex by remember(points, today) {
        mutableIntStateOf(defaultSelectedForecastIndex(points, today))
    }
    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[safeIndex]

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ext.cardBg,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = if (ext.isDark) 0.dp else 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val stdShort = strings.standardShort(aqiStandard)
                Text(
                    text = if (strings.isEnglish) {
                        "${strings.forecastTitlePrefix} ($stdShort)"
                    } else {
                        "${strings.forecastTitlePrefix}（$stdShort）"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ChartModeToggle(
                    selected = chartMode,
                    barLabel = strings.chartBar,
                    lineLabel = strings.chartLine,
                    onSelect = { chartMode = it }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableTabs.forEach { tab ->
                    FilterChip(
                        selected = tab == activeMetric,
                        onClick = { selectedMetric = tab },
                        label = { Text(tab.label) }
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ext.innerSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        points.forEachIndexed { idx, pt ->
                            val valueText = (pt.avg ?: pt.max ?: pt.min)?.toString() ?: "—"
                            Text(
                                text = valueText,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedIndex = idx },
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Medium,
                                color = if (idx == safeIndex) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1
                            )
                        }
                    }

                    when (chartMode) {
                        ForecastChartMode.BAR -> ForecastBarCanvas(
                            points = points,
                            isAqiScale = activeMetric.isAqiScale,
                            selectedIndex = safeIndex
                        )

                        ForecastChartMode.LINE -> ForecastLineCanvas(
                            points = points,
                            isAqiScale = activeMetric.isAqiScale,
                            selectedIndex = safeIndex
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        points.forEachIndexed { idx, pt ->
                            val isSel = idx == safeIndex
                            val isToday = idx == todayIndex
                            Text(
                                text = formatForecastAxisLabel(pt.day, today, strings.todayLabel),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isSel) ext.navActiveBg else Color.Transparent
                                    )
                                    .clickable { selectedIndex = idx }
                                    .padding(vertical = 3.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp,
                                fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isSel -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = ext.innerSurface
            ) {
                val summary = buildString {
                    append(
                        formatForecastDetailDate(
                            day = selectedPoint.day,
                            today = today,
                            todayLabel = strings.todayLabel,
                            yesterdayLabel = strings.yesterdayLabel,
                            isEnglish = strings.isEnglish
                        )
                    )
                    append(if (strings.isEnglish) ": " else "：")
                    append("${strings.forecastAvg} ${selectedPoint.avg?.toString() ?: "—"}")
                    append(" · ${strings.forecastMin} ${selectedPoint.min?.toString() ?: "—"}")
                    append(" / ${strings.forecastMax} ${selectedPoint.max?.toString() ?: "—"}")
                }
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (chartMode == ForecastChartMode.BAR) {
                            strings.forecastTapHintBar
                        } else {
                            strings.forecastTapHintLine
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartModeToggle(
    selected: ForecastChartMode,
    barLabel: String,
    lineLabel: String,
    onSelect: (ForecastChartMode) -> Unit
) {
    val ext = LocalWeatherAqiColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = ext.pillBg
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ForecastChartMode.entries.forEach { mode ->
                val active = mode == selected
                val label = if (mode == ForecastChartMode.BAR) barLabel else lineLabel
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .clickable { onSelect(mode) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ForecastBarCanvas(
    points: List<DailyForecastPoint>,
    isAqiScale: Boolean,
    selectedIndex: Int
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val maxScale = remember(points, isAqiScale) { computeChartMaxScale(points, isAqiScale) }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
    ) {
        val w = size.width
        val h = size.height
        val topPad = 6.dp.toPx()
        val bottomPad = 4.dp.toPx()
        val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)
        val baselineY = h - bottomPad

        val refLines = if (isAqiScale) listOf(50f, 100f, 150f, 200f) else listOf(3f, 6f, 9f)
        refLines.filter { it < maxScale }.forEach { ref ->
            val y = baselineY - (ref / maxScale) * plotH
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }

        val count = points.size
        val slotW = w / count
        val barW = (slotW * 0.46f).coerceAtMost(26.dp.toPx())
        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

        points.forEachIndexed { idx, pt ->
            val cx = slotW * (idx + 0.5f)
            val avgVal = (pt.avg ?: pt.max ?: pt.min ?: 0).coerceAtLeast(0).toFloat()
            val maxVal = (pt.max ?: pt.avg ?: 0).coerceAtLeast(avgVal.toInt()).toFloat()

            val barColor = if (isAqiScale) {
                aqiAccentColor(AqiLevel.fromAqi(avgVal.toInt()))
            } else {
                primaryColor
            }

            if (maxVal > 0f) {
                val maxH = ((maxVal / maxScale) * plotH).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = barColor.copy(alpha = 0.24f),
                    topLeft = Offset(cx - barW / 2f, baselineY - maxH),
                    size = Size(barW, maxH),
                    cornerRadius = corner
                )
            }

            if (avgVal > 0f) {
                val avgH = ((avgVal / maxScale) * plotH).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(cx - barW / 2f, baselineY - avgH),
                    size = Size(barW, avgH),
                    cornerRadius = corner
                )
            }

            if (idx == selectedIndex) {
                drawLine(
                    color = primaryColor,
                    start = Offset(cx - barW / 2f, baselineY + 2.dp.toPx()),
                    end = Offset(cx + barW / 2f, baselineY + 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun ForecastLineCanvas(
    points: List<DailyForecastPoint>,
    isAqiScale: Boolean,
    selectedIndex: Int
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val lineColor = MaterialTheme.colorScheme.primary
    val bandColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    val boundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
    val maxScale = remember(points, isAqiScale) { computeChartMaxScale(points, isAqiScale) }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
    ) {
        val w = size.width
        val h = size.height
        val topPad = 10.dp.toPx()
        val bottomPad = 8.dp.toPx()
        val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)
        val baselineY = h - bottomPad

        val refLines = if (isAqiScale) listOf(50f, 100f, 150f, 200f) else listOf(3f, 6f, 9f)
        refLines.filter { it < maxScale }.forEach { ref ->
            val y = baselineY - (ref / maxScale) * plotH
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }

        val count = points.size
        val slotW = w / count
        val avgOffsets = mutableListOf<Offset>()
        val maxOffsets = mutableListOf<Offset>()
        val minOffsets = mutableListOf<Offset>()

        points.forEachIndexed { idx, pt ->
            val cx = slotW * (idx + 0.5f)
            val avgVal = (pt.avg ?: pt.max ?: pt.min ?: 0).coerceAtLeast(0).toFloat()
            val maxVal = (pt.max ?: pt.avg ?: 0).coerceAtLeast(avgVal.toInt()).toFloat()
            val minVal = (pt.min ?: pt.avg ?: 0).coerceIn(0, avgVal.toInt()).toFloat()

            avgOffsets.add(Offset(cx, baselineY - (avgVal / maxScale) * plotH))
            maxOffsets.add(Offset(cx, baselineY - (maxVal / maxScale) * plotH))
            minOffsets.add(Offset(cx, baselineY - (minVal / maxScale) * plotH))
        }

        if (count >= 2) {
            val bandPath = Path().apply {
                moveTo(maxOffsets.first().x, maxOffsets.first().y)
                for (i in 1 until count) lineTo(maxOffsets[i].x, maxOffsets[i].y)
                for (i in count - 1 downTo 0) lineTo(minOffsets[i].x, minOffsets[i].y)
                close()
            }
            drawPath(bandPath, color = bandColor)

            val upperPath = Path().apply {
                moveTo(maxOffsets.first().x, maxOffsets.first().y)
                for (i in 1 until count) lineTo(maxOffsets[i].x, maxOffsets[i].y)
            }
            val lowerPath = Path().apply {
                moveTo(minOffsets.first().x, minOffsets.first().y)
                for (i in 1 until count) lineTo(minOffsets[i].x, minOffsets[i].y)
            }
            drawPath(upperPath, color = boundColor, style = Stroke(width = 1.dp.toPx()))
            drawPath(lowerPath, color = boundColor, style = Stroke(width = 1.dp.toPx()))

            val avgPath = Path().apply {
                moveTo(avgOffsets.first().x, avgOffsets.first().y)
                for (i in 1 until count) lineTo(avgOffsets[i].x, avgOffsets[i].y)
            }
            drawPath(
                path = avgPath,
                color = lineColor,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        points.forEachIndexed { idx, pt ->
            val center = avgOffsets[idx]
            val avgVal = (pt.avg ?: pt.max ?: pt.min ?: 0).coerceAtLeast(0)
            val dotColor = if (isAqiScale) {
                aqiAccentColor(AqiLevel.fromAqi(avgVal))
            } else {
                lineColor
            }
            val outerR = (if (idx == selectedIndex) 6.5f else 5.2f).dp.toPx()
            val innerR = (if (idx == selectedIndex) 4.6f else 3.6f).dp.toPx()
            drawCircle(color = Color.White, radius = outerR, center = center)
            drawCircle(color = dotColor, radius = innerR, center = center)
        }
    }
}

internal fun computeChartMaxScale(points: List<DailyForecastPoint>, isAqiScale: Boolean): Float {
    val peak = points.maxOfOrNull { max(it.max ?: 0, it.avg ?: 0) } ?: 0
    return if (isAqiScale) {
        max(100, ((peak + 29) / 25) * 25).toFloat()
    } else {
        max(6, peak + 2).toFloat()
    }
}

internal fun parseForecastLocalDate(day: String): LocalDate? {
    return runCatching { LocalDate.parse(day.trim()) }.getOrNull()
}

internal fun filterForecastPointsFromYesterday(
    points: List<DailyForecastPoint>,
    today: LocalDate,
    maxDays: Int = 7
): List<DailyForecastPoint> {
    if (points.isEmpty()) return emptyList()
    val earliest = today.minusDays(1)
    val parsed = points.mapNotNull { point ->
        parseForecastLocalDate(point.day)?.let { date -> date to point }
    }
    if (parsed.isEmpty()) return points.take(maxDays)

    val upcoming = parsed
        .filter { (date, _) -> !date.isBefore(earliest) }
        .sortedBy { (date, _) -> date }
        .map { (_, point) -> point }
        .take(maxDays)

    return if (upcoming.isNotEmpty()) {
        upcoming
    } else {
        parsed.sortedBy { (date, _) -> date }
            .map { (_, point) -> point }
            .takeLast(minOf(maxDays, parsed.size))
    }
}

internal fun defaultSelectedForecastIndex(
    points: List<DailyForecastPoint>,
    today: LocalDate
): Int {
    val idx = points.indexOfFirst { parseForecastLocalDate(it.day) == today }
    return if (idx >= 0) idx else 0
}

internal fun formatForecastAxisLabel(
    day: String,
    today: LocalDate,
    todayLabel: String = "今天"
): String {
    return if (parseForecastLocalDate(day) == today) {
        todayLabel
    } else {
        formatShortForecastDay(day)
    }
}

internal fun formatForecastDetailDate(
    day: String,
    today: LocalDate,
    todayLabel: String = "今天",
    yesterdayLabel: String = "昨天",
    isEnglish: Boolean = false
): String {
    val trimmed = day.trim()
    return when (parseForecastLocalDate(trimmed)) {
        today -> if (isEnglish) "$todayLabel ($trimmed)" else "$todayLabel（$trimmed）"
        today.minusDays(1) -> if (isEnglish) "$yesterdayLabel ($trimmed)" else "$yesterdayLabel（$trimmed）"
        else -> trimmed
    }
}

internal fun formatShortForecastDay(day: String): String {
    val trimmed = day.trim()
    return if (trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-') {
        "${trimmed.substring(5, 7)}/${trimmed.substring(8, 10)}"
    } else {
        trimmed.takeLast(5)
    }
}
