package com.weatheraqi.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.DailyForecast
import com.weatheraqi.app.data.model.WeatherConditionKind
import com.weatheraqi.app.ui.theme.LocalWeatherAqiColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun AppScreenBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LocalWeatherAqiColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ext.bgTop, ext.bgBottom)))
    ) {
        if (ext.isDark) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                val glow = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4F6DF5).copy(alpha = 0.22f),
                        Color(0xFF38BDF8).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.15f),
                    radius = size.width * 0.75f
                )
                drawRect(brush = glow)

                val arcPath = Path().apply {
                    moveTo(0f, size.height * 0.52f)
                    quadraticTo(
                        size.width * 0.35f,
                        size.height * 0.20f,
                        size.width * 0.72f,
                        size.height * 0.44f
                    )
                    quadraticTo(
                        size.width * 0.90f,
                        size.height * 0.56f,
                        size.width,
                        size.height * 0.36f
                    )
                }
                drawPath(
                    path = arcPath,
                    color = Color(0xFF6C8CFF).copy(alpha = 0.20f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

internal fun aqiSpectrumFraction(aqi: Int?): Float {
    val v = (aqi ?: 0).coerceAtLeast(0).toFloat()
    return when {
        v <= 50f -> (v / 50f) * 0.20f
        v <= 100f -> 0.20f + ((v - 50f) / 50f) * 0.20f
        v <= 150f -> 0.40f + ((v - 100f) / 50f) * 0.20f
        v <= 200f -> 0.60f + ((v - 150f) / 50f) * 0.15f
        v <= 300f -> 0.75f + ((v - 200f) / 100f) * 0.15f
        else -> (0.90f + ((v - 300f) / 200f) * 0.10f).coerceAtMost(1f)
    }
}

fun aqiAccentColor(level: AqiLevel): Color = when (level) {
    AqiLevel.GOOD -> Color(0xFF22C55E)
    AqiLevel.MODERATE -> Color(0xFFFACC15)
    AqiLevel.UNHEALTHY_SENSITIVE -> Color(0xFFF97316)
    AqiLevel.UNHEALTHY -> Color(0xFFEF4444)
    AqiLevel.VERY_UNHEALTHY -> Color(0xFFA855F7)
    AqiLevel.HAZARDOUS -> Color(0xFF9F1239)
    AqiLevel.UNKNOWN -> Color(0xFF94A3B8)
}

fun aqiBadgeTextColor(level: AqiLevel): Color = when (level) {
    AqiLevel.MODERATE -> Color(0xFF4A3400)
    AqiLevel.UNHEALTHY_SENSITIVE -> Color(0xFF431407)
    else -> Color.White
}

fun aqiPollutantArcColor(level: AqiLevel, isDark: Boolean): Color = if (isDark) {
    when (level) {
        AqiLevel.GOOD -> Color(0xFF34D399)
        AqiLevel.MODERATE -> Color(0xFFFACC15)
        AqiLevel.UNHEALTHY_SENSITIVE -> Color(0xFFFB923C)
        AqiLevel.UNHEALTHY -> Color(0xFFF87171)
        AqiLevel.VERY_UNHEALTHY -> Color(0xFFC084FC)
        AqiLevel.HAZARDOUS -> Color(0xFFFB7185)
        AqiLevel.UNKNOWN -> Color(0xFF94A3B8)
    }
} else {
    when (level) {
        AqiLevel.GOOD -> Color(0xFF16A34A)
        AqiLevel.MODERATE -> Color(0xFFCA8A04)
        AqiLevel.UNHEALTHY_SENSITIVE -> Color(0xFFEA580C)
        AqiLevel.UNHEALTHY -> Color(0xFFDC2626)
        AqiLevel.VERY_UNHEALTHY -> Color(0xFF9333EA)
        AqiLevel.HAZARDOUS -> Color(0xFF9F1239)
        AqiLevel.UNKNOWN -> Color(0xFF64748B)
    }
}

@Composable
fun AqiSpectrumBar(
    aqi: Int?,
    modifier: Modifier = Modifier
) {
    val level = AqiLevel.fromAqi(aqi)
    val knobColor = aqiAccentColor(level)
    val fraction = aqiSpectrumFraction(aqi)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
    ) {
        val barH = 9.dp.toPx()
        val barY = (size.height - barH) / 2f
        val radius = CornerRadius(barH / 2f, barH / 2f)

        val gradient = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF22C55E),
                Color(0xFFFACC15),
                Color(0xFFF97316),
                Color(0xFFEF4444),
                Color(0xFFA855F7),
                Color(0xFF881337)
            )
        )
        drawRoundRect(
            brush = gradient,
            topLeft = Offset(0f, barY),
            size = Size(size.width, barH),
            cornerRadius = radius
        )

        if (aqi != null) {
            val outerR = 8.5.dp.toPx()
            val innerR = 5.5.dp.toPx()
            val cx = (size.width * fraction).coerceIn(outerR, size.width - outerR)
            val cy = size.height / 2f
            drawCircle(color = Color.White, radius = outerR, center = Offset(cx, cy))
            drawCircle(color = knobColor, radius = innerR, center = Offset(cx, cy))
        }
    }
}

@Composable
fun WeatherConditionIcon(
    kind: WeatherConditionKind,
    modifier: Modifier = Modifier.size(width = 86.dp, height = 64.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.54f

        fun drawSun(sunCenter: Offset, radius: Float) {
            drawCircle(color = Color(0xFFFFC83D).copy(alpha = 0.28f), radius = radius * 1.28f, center = sunCenter)
            drawCircle(color = Color(0xFFFFC42E), radius = radius, center = sunCenter)
            drawCircle(color = Color(0xFFFFDA66), radius = radius * 0.78f, center = sunCenter)
        }

        fun drawCloud(offsetY: Float = 0f, tint: Color = Color.White) {
            val baseY = cy + offsetY
            // soft shadow
            drawRoundRect(
                color = Color(0xFFBFD4F5).copy(alpha = 0.55f),
                topLeft = Offset(cx - w * 0.36f, baseY + h * 0.08f),
                size = Size(w * 0.72f, h * 0.28f),
                cornerRadius = CornerRadius(h * 0.14f, h * 0.14f)
            )
            drawCircle(color = tint, radius = h * 0.26f, center = Offset(cx - w * 0.04f, baseY - h * 0.04f))
            drawCircle(color = tint, radius = h * 0.20f, center = Offset(cx - w * 0.22f, baseY + h * 0.10f))
            drawCircle(color = tint, radius = h * 0.20f, center = Offset(cx + w * 0.18f, baseY + h * 0.10f))
            drawRoundRect(
                color = tint,
                topLeft = Offset(cx - w * 0.36f, baseY + h * 0.04f),
                size = Size(w * 0.70f, h * 0.26f),
                cornerRadius = CornerRadius(h * 0.13f, h * 0.13f)
            )
        }

        when (kind) {
            WeatherConditionKind.CLEAR -> drawSun(Offset(cx, cy - h * 0.04f), h * 0.32f)
            WeatherConditionKind.PARTLY_CLOUDY -> {
                drawSun(Offset(cx + w * 0.18f, cy - h * 0.18f), h * 0.24f)
                drawCloud()
            }
            WeatherConditionKind.CLOUDY -> drawCloud(tint = Color(0xFFF3F6FC))
            WeatherConditionKind.FOG -> {
                drawCloud(offsetY = -h * 0.08f, tint = Color(0xFFEAF0FA))
                listOf(0.24f, 0.34f).forEach { dy ->
                    drawLine(
                        color = Color(0xFF94A3B8),
                        start = Offset(cx - w * 0.26f, cy + h * dy),
                        end = Offset(cx + w * 0.26f, cy + h * dy),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherConditionKind.RAIN -> {
                drawCloud(offsetY = -h * 0.10f, tint = Color(0xFFEBF2FC))
                listOf(-0.16f, 0.0f, 0.16f).forEach { dx ->
                    drawLine(
                        color = Color(0xFF3B82F6),
                        start = Offset(cx + w * dx, cy + h * 0.22f),
                        end = Offset(cx + w * (dx - 0.05f), cy + h * 0.38f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherConditionKind.SNOW -> {
                drawCloud(offsetY = -h * 0.10f, tint = Color(0xFFF1F5FD))
                listOf(-0.16f, 0.0f, 0.16f).forEach { dx ->
                    drawCircle(
                        color = Color(0xFF60A5FA),
                        radius = 3.dp.toPx(),
                        center = Offset(cx + w * dx, cy + h * 0.30f)
                    )
                }
            }
            WeatherConditionKind.THUNDER -> {
                drawCloud(offsetY = -h * 0.10f, tint = Color(0xFFE2E8F0))
                val bolt = Path().apply {
                    moveTo(cx + w * 0.02f, cy + h * 0.16f)
                    lineTo(cx - w * 0.08f, cy + h * 0.30f)
                    lineTo(cx + w * 0.02f, cy + h * 0.30f)
                    lineTo(cx - w * 0.06f, cy + h * 0.44f)
                }
                drawPath(
                    path = bolt,
                    color = Color(0xFFF59E0B),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
fun ForecastMiniBarsAccent(
    forecast: DailyForecast,
    modifier: Modifier = Modifier.size(width = 96.dp, height = 50.dp)
) {
    val rawVals = forecast.pm25.ifEmpty { forecast.pm10 }.mapNotNull { it.avg ?: it.max }.take(8)
    val bars = if (rawVals.size >= 4) {
        val peak = rawVals.max().coerceAtLeast(50).toFloat()
        rawVals.map { (it / peak).coerceIn(0.22f, 1.0f) }
    } else {
        listOf(0.28f, 0.40f, 0.56f, 0.42f, 0.50f, 0.68f, 0.85f, 0.72f)
    }

    Canvas(modifier = modifier) {
        val n = bars.size
        val gap = 4.5.dp.toPx()
        val bw = ((size.width - gap * (n - 1)) / n).coerceAtLeast(3.dp.toPx())
        bars.forEachIndexed { idx, frac ->
            val t = if (n > 1) idx.toFloat() / (n - 1) else 1f
            val color = Color(
                red = (0.30f + 0.28f * t).coerceIn(0f, 1f),
                green = (0.38f + 0.30f * t).coerceIn(0f, 1f),
                blue = (0.72f + 0.28f * t).coerceIn(0f, 1f),
                alpha = 0.75f + 0.25f * t
            )
            val bh = (size.height * frac).coerceAtLeast(6.dp.toPx())
            val x = idx * (bw + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f)
            )
        }
    }
}

@Composable
fun PollutantVectorIcon(
    kind: String,
    tint: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension / 24f
        val stroke = 1.75f * u

        when (kind) {
            "PM2.5" -> {
                // Fine particulate matter: crisp 7-dot tight micro-grid
                val dots = listOf(
                    0f to -6f,
                    -5.2f to -3f,
                    5.2f to -3f,
                    0f to 0f,
                    -5.2f to 3f,
                    5.2f to 3f,
                    0f to 6f
                )
                dots.forEach { (dx, dy) ->
                    drawCircle(color = tint, radius = 1.55f * u, center = Offset(cx + dx * u, cy + dy * u))
                }
            }

            "PM10" -> {
                // Coarse particulate matter: 3 distinctly larger clean hollow circles
                val specs = listOf(
                    Triple(-4.8f, -3.6f, 3.0f),
                    Triple(4.6f, -1.8f, 3.4f),
                    Triple(-1.0f, 4.8f, 2.7f)
                )
                specs.forEach { (dx, dy, r) ->
                    drawCircle(
                        color = tint,
                        radius = r * u,
                        center = Offset(cx + dx * u, cy + dy * u),
                        style = Stroke(width = stroke)
                    )
                }
            }

            "O₃" -> {
                // Ozone: rising sun core + UV rays + protective ozone layer arc above
                val rArc = 9.0f * u
                drawArc(
                    color = tint,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - rArc, cy - rArc + 1.5f * u),
                    size = Size(rArc * 2f, rArc * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                val sy = cy + 2.5f * u
                drawCircle(
                    color = tint,
                    radius = 3.4f * u,
                    center = Offset(cx, sy),
                    style = Stroke(width = stroke)
                )
                for (deg in intArrayOf(-90, -135, -45)) {
                    val rad = deg * PI / 180.0
                    drawLine(
                        color = tint,
                        start = Offset(cx + (cos(rad) * 5.2f * u).toFloat(), sy + (sin(rad) * 5.2f * u).toFloat()),
                        end = Offset(cx + (cos(rad) * 6.9f * u).toFloat(), sy + (sin(rad) * 6.9f * u).toFloat()),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }

            "NO₂" -> {
                // Traffic exhaust: minimalist symmetrical front car silhouette
                val roof = Path().apply {
                    moveTo(cx - 5.5f * u, cy - 0.5f * u)
                    lineTo(cx - 3.8f * u, cy - 5.8f * u)
                    lineTo(cx + 3.8f * u, cy - 5.8f * u)
                    lineTo(cx + 5.5f * u, cy - 0.5f * u)
                }
                drawPath(roof, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - 7.5f * u, cy - 0.8f * u),
                    size = Size(15f * u, 6.0f * u),
                    cornerRadius = CornerRadius(2.2f * u, 2.2f * u),
                    style = Stroke(width = stroke)
                )
                drawLine(tint, Offset(cx - 5.2f * u, cy + 5.2f * u), Offset(cx - 5.2f * u, cy + 7.6f * u), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + 5.2f * u, cy + 5.2f * u), Offset(cx + 5.2f * u, cy + 7.6f * u), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
                drawCircle(color = tint, radius = 1.15f * u, center = Offset(cx - 4.4f * u, cy + 2.0f * u))
                drawCircle(color = tint, radius = 1.15f * u, center = Offset(cx + 4.4f * u, cy + 2.0f * u))
            }

            "SO₂" -> {
                // Industrial coal/power emissions: symmetrical sawtooth factory + tall stack + smoke arc
                val factory = Path().apply {
                    moveTo(cx - 8.0f * u, cy + 7.5f * u)
                    lineTo(cx - 8.0f * u, cy - 0.5f * u)
                    lineTo(cx - 3.5f * u, cy + 2.2f * u)
                    lineTo(cx - 3.5f * u, cy - 0.5f * u)
                    lineTo(cx + 1.5f * u, cy + 2.2f * u)
                    lineTo(cx + 1.5f * u, cy - 0.5f * u)
                    lineTo(cx + 8.0f * u, cy - 0.5f * u)
                    lineTo(cx + 8.0f * u, cy + 7.5f * u)
                    close()
                }
                drawPath(factory, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
                val stack = Path().apply {
                    moveTo(cx + 3.2f * u, cy - 0.5f * u)
                    lineTo(cx + 3.8f * u, cy - 7.2f * u)
                    lineTo(cx + 6.4f * u, cy - 7.2f * u)
                    lineTo(cx + 7.0f * u, cy - 0.5f * u)
                }
                drawPath(stack, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawArc(
                    color = tint,
                    startAngle = 185f,
                    sweepAngle = 165f,
                    useCenter = false,
                    topLeft = Offset(cx + 1.2f * u, cy - 10.6f * u),
                    size = Size(5.0f * u, 2.8f * u),
                    style = Stroke(width = stroke * 0.8f, cap = StrokeCap.Round)
                )
            }

            else -> {
                // CO (incomplete combustion): minimalist double-contour flame teardrop
                val outer = Path().apply {
                    moveTo(cx, cy - 8.5f * u)
                    cubicTo(cx + 5.0f * u, cy - 3.0f * u, cx + 7.4f * u, cy + 2.2f * u, cx + 5.2f * u, cy + 5.6f * u)
                    cubicTo(cx + 3.2f * u, cy + 8.2f * u, cx - 3.2f * u, cy + 8.2f * u, cx - 5.2f * u, cy + 5.6f * u)
                    cubicTo(cx - 7.4f * u, cy + 2.2f * u, cx - 5.0f * u, cy - 3.0f * u, cx, cy - 8.5f * u)
                    close()
                }
                drawPath(outer, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
                val inner = Path().apply {
                    moveTo(cx, cy + 0.5f * u)
                    cubicTo(cx + 2.6f * u, cy + 3.2f * u, cx + 2.4f * u, cy + 6.2f * u, cx, cy + 6.4f * u)
                    cubicTo(cx - 2.4f * u, cy + 6.2f * u, cx - 2.6f * u, cy + 3.2f * u, cx, cy + 0.5f * u)
                    close()
                }
                drawPath(inner, color = tint, style = Stroke(width = stroke * 0.8f, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun PollutantArcGauge(
    rawValue: Double,
    valueText: String,
    levelText: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalWeatherAqiColors.current
    val trackColor = if (ext.isDark) Color(0xFF323C58) else Color(0xFFDEE6F4)
    val sweep = max(14f, 240f * min(1f, (rawValue.toFloat().coerceAtLeast(0f) / 150f)))

    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.4.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = 150f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        Text(
            text = levelText,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 1.dp)
        )
    }
}

@Composable
fun WeatherMetricIcon(
    kind: String,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension / 24f
        val stroke = 2.0f * u

        when (kind) {
            "temp" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - 2.8f * u, cy - 9.5f * u),
                    size = Size(5.6f * u, 12.5f * u),
                    cornerRadius = CornerRadius(2.8f * u, 2.8f * u),
                    style = Stroke(width = stroke)
                )
                drawCircle(color = tint, radius = 5.0f * u, center = Offset(cx, cy + 5.5f * u), style = Stroke(width = stroke))
                drawCircle(color = tint, radius = 2.5f * u, center = Offset(cx, cy + 5.5f * u))
                drawLine(tint, Offset(cx, cy - 4.5f * u), Offset(cx, cy + 3.5f * u), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            }

            "hum" -> {
                val p = Path().apply {
                    moveTo(cx, cy - 9f * u)
                    cubicTo(cx + 8f * u, cy - 0.5f * u, cx + 8f * u, cy + 8.5f * u, cx, cy + 8.5f * u)
                    cubicTo(cx - 8f * u, cy + 8.5f * u, cx - 8f * u, cy - 0.5f * u, cx, cy - 9f * u)
                    close()
                }
                drawPath(p, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            else -> {
                drawLine(tint, Offset(cx - 8.5f * u, cy - 4f * u), Offset(cx + 5f * u, cy - 4f * u), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - 9.5f * u, cy), Offset(cx + 8.5f * u, cy), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - 6.5f * u, cy + 4f * u), Offset(cx + 3.5f * u, cy + 4f * u), strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    }
}
