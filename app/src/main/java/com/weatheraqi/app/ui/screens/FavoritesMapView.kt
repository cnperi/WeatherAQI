package com.weatheraqi.app.ui.screens

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.weatheraqi.app.R
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiColorResolver
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.ui.WeatherAqiUiState
import com.weatheraqi.app.ui.i18n.LocalAppStrings
import com.weatheraqi.app.ui.theme.LocalWeatherAqiColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private object OfflineVectorMapCache {
    @Volatile
    private var cached: OfflineVectorMapData? = null

    suspend fun load(context: Context): OfflineVectorMapData {
        cached?.let { return it }
        return withContext(Dispatchers.IO) {
            cached?.let { return@withContext it }
            val parsed = context.resources.openRawResource(R.raw.world_vector_map).use { stream ->
                parseWorldVectorMap(stream)
            }
            cached = parsed
            parsed
        }
    }
}

private data class OfflineMapThemeColors(
    val oceanTop: Color,
    val oceanBottom: Color,
    val landFill: Color,
    val coastlineStroke: Color,
    val lakeFill: Color,
    val lakeStroke: Color,
    val riverStroke: Color,
    val gridLine: Color,
    val refCityDot: Color,
    val refCityText: Color,
    val scaleBarColor: Color,
    val controlBg: Color,
    val controlBorder: Color,
    val controlFg: Color
)

private fun offlineMapPalette(isDark: Boolean): OfflineMapThemeColors = if (isDark) {
    OfflineMapThemeColors(
        oceanTop = Color(0xFF0A1529),
        oceanBottom = Color(0xFF0E1E3B),
        landFill = Color(0xFF1A2D49),
        coastlineStroke = Color(0xFF3E6596),
        lakeFill = Color(0xFF0E1D37),
        lakeStroke = Color(0xFF2B4B75),
        riverStroke = Color(0xFF2A4D7A),
        gridLine = Color(0x1E8CB4EE),
        refCityDot = Color(0x807CA0CC),
        refCityText = Color(0x9E87A8D0),
        scaleBarColor = Color(0xB8CFE2FA),
        controlBg = Color(0xE013213B),
        controlBorder = Color(0x405A84B8),
        controlFg = Color(0xFFEAF2FF)
    )
} else {
    OfflineMapThemeColors(
        oceanTop = Color(0xFFD6E9FA),
        oceanBottom = Color(0xFFE5F2FD),
        landFill = Color(0xFFF8FBFF),
        coastlineStroke = Color(0xFFAAC4DE),
        lakeFill = Color(0xFFD7EAF9),
        lakeStroke = Color(0xFFB3CCE4),
        riverStroke = Color(0xFFB8D3EC),
        gridLine = Color(0x18254F7D),
        refCityDot = Color(0x886B849E),
        refCityText = Color(0xB05E7791),
        scaleBarColor = Color(0xB839526D),
        controlBg = Color(0xEBFFFFFF),
        controlBorder = Color(0x336C8EB0),
        controlFg = Color(0xFF1D3550)
    )
}

@Composable
fun FavoritesMapSection(
    uiState: WeatherAqiUiState,
    onSelectStation: (Int?) -> Unit,
    onRefreshAllFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    val density = LocalDensity.current
    val palette = remember(ext.isDark) { offlineMapPalette(ext.isDark) }

    val mapData = remember(
        uiState.favorites,
        uiState.displayFeed,
        uiState.lastLocation,
        uiState.selectedStationId,
        uiState.aqiStandard,
        strings.isEnglish
    ) {
        buildFavoritesMapData(uiState, isEnglish = strings.isEnglish)
    }

    var vectorMap by remember { mutableStateOf<OfflineVectorMapData?>(null) }
    LaunchedEffect(context) {
        vectorMap = OfflineVectorMapCache.load(context)
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var centerX by remember { mutableFloatStateOf(OfflineMapProjection.lonToMercatorX(108.0)) }
    var centerY by remember { mutableFloatStateOf(OfflineMapProjection.latToMercatorY(34.0)) }
    var zoom by remember { mutableFloatStateOf(5.5f) }
    var didInitialFit by remember { mutableStateOf(false) }

    var selectedPinKey by remember { mutableStateOf<String?>(null) }
    val selectedPin = mapData.pins.firstOrNull { it.key == selectedPinKey }
    var hasAutoRefreshedMissing by remember { mutableStateOf(false) }

    LaunchedEffect(mapData.missingCoordCount) {
        if (mapData.missingCoordCount > 0 && !hasAutoRefreshedMissing && !uiState.isRefreshingFavorites) {
            hasAutoRefreshedMissing = true
            onRefreshAllFavorites()
        }
    }

    fun fitAllPins() {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return
        val fitted = OfflineMapProjection.computeFitViewport(
            pins = mapData.pins,
            viewportWidthPx = canvasSize.width.toFloat(),
            viewportHeightPx = canvasSize.height.toFloat()
        )
        centerX = fitted.centerX
        centerY = fitted.centerY
        zoom = fitted.zoom
    }

    LaunchedEffect(canvasSize, mapData.pins) {
        if (!didInitialFit && canvasSize.width > 0 && canvasSize.height > 0) {
            didInitialFit = true
            fitAllPins()
        }
    }

    val baseWorldPx = max(canvasSize.width.toFloat(), 1f)
    val worldPixels = baseWorldPx * zoom
    val halfW = canvasSize.width / 2f
    val halfH = canvasSize.height / 2f

    fun projectToScreen(mx: Float, my: Float): Offset {
        var dx = mx - centerX
        if (dx > 0.5f) dx -= 1f
        if (dx < -0.5f) dx += 1f
        val sx = dx * worldPixels + halfW
        val sy = (my - centerY) * worldPixels + halfH
        return Offset(sx, sy)
    }

    val pinScreenPositions = remember(mapData.pins, centerX, centerY, zoom, canvasSize) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            emptyList()
        } else {
            mapData.pins.map { pin ->
                val mx = OfflineMapProjection.lonToMercatorX(pin.longitude)
                val my = OfflineMapProjection.latToMercatorY(pin.latitude)
                pin to projectToScreen(mx, my)
            }
        }
    }

    val refCityTextPaint = remember(palette.refCityText, density.density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.refCityText.toArgb()
            textSize = 10.5f * density.density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }

    val scaleBarSpec = remember(centerY, worldPixels, uiState.measurementUnit, density.density) {
        if (canvasSize.width <= 0) {
            null
        } else {
            OfflineMapProjection.computeScaleBar(
                centerLat = OfflineMapProjection.mercatorYToLat(centerY),
                worldPixels = worldPixels,
                minBarPx = 46f * density.density,
                maxBarPx = 96f * density.density,
                isImperial = uiState.measurementUnit == MeasurementUnit.IMPERIAL
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    val curW = size.width.toFloat().coerceAtLeast(1f)
                    val curH = size.height.toFloat().coerceAtLeast(1f)
                    val oldWorld = curW * zoom
                    val newZoom = (zoom * gestureZoom).coerceIn(
                        OfflineMapProjection.MIN_ZOOM,
                        OfflineMapProjection.MAX_ZOOM
                    )
                    val newWorld = curW * newZoom

                    // Keep the pinch centroid anchored to the same geographic coordinate
                    val anchorMx = centerX + (centroid.x - curW / 2f) / oldWorld
                    val anchorMy = centerY + (centroid.y - curH / 2f) / oldWorld

                    val nextCx = anchorMx - (centroid.x - curW / 2f + pan.x) / newWorld
                    val nextCy = anchorMy - (centroid.y - curH / 2f + pan.y) / newWorld

                    zoom = newZoom
                    centerX = OfflineMapProjection.wrapMercatorX(nextCx)
                    centerY = OfflineMapProjection.clampCenterY(nextCy, curH, newWorld)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        selectedPinKey = null
                    },
                    onDoubleTap = { tapOffset ->
                        val curW = size.width.toFloat().coerceAtLeast(1f)
                        val curH = size.height.toFloat().coerceAtLeast(1f)
                        val oldWorld = curW * zoom
                        val newZoom = (zoom * 1.9f).coerceIn(
                            OfflineMapProjection.MIN_ZOOM,
                            OfflineMapProjection.MAX_ZOOM
                        )
                        val newWorld = curW * newZoom
                        val anchorMx = centerX + (tapOffset.x - curW / 2f) / oldWorld
                        val anchorMy = centerY + (tapOffset.y - curH / 2f) / oldWorld
                        zoom = newZoom
                        centerX = OfflineMapProjection.wrapMercatorX(anchorMx)
                        centerY = OfflineMapProjection.clampCenterY(anchorMy, curH, newWorld)
                    }
                )
            }
    ) {
        // 1. Offline vector geography canvas (Natural Earth 1:50m)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.oceanTop, palette.oceanBottom)
                )
            )

            val width = size.width
            val height = size.height
            if (width <= 1f || height <= 1f) return@Canvas

            val wPx = width * zoom
            val hW = width / 2f
            val hH = height / 2f

            val visMinX = centerX - hW / wPx
            val visMaxX = centerX + hW / wPx
            val visMinY = (centerY - hH / wPx).coerceAtLeast(0f)
            val visMaxY = (centerY + hH / wPx).coerceAtMost(1f)

            // Adaptive latitude/longitude graticule
            drawGraticule(
                centerX = centerX,
                centerY = centerY,
                worldPixels = wPx,
                visMinX = visMinX,
                visMaxX = visMaxX,
                visMinY = visMinY,
                visMaxY = visMaxY,
                lineColor = palette.gridLine
            )

            val map = vectorMap
            if (map != null) {
                val wrapStart = floor(visMinX.toDouble()).toInt()
                val wrapEnd = floor(visMaxX.toDouble()).toInt()
                val reusablePath = Path()
                val coastStroke = Stroke(
                    width = 1.05.dp.toPx(),
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                )
                val lakeStroke = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Round)
                val riverAlpha = ((zoom - 2.2f) / 6f).coerceIn(0.32f, 0.9f)
                val riverStroke = Stroke(
                    width = (if (zoom >= 10f) 1.05f else 0.8f).dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                for (wrap in wrapStart..wrapEnd) {
                    val wrapF = wrap.toFloat()

                    // Land polygons
                    for (shape in map.landPolygons) {
                        val sMinX = shape.minX + wrapF
                        val sMaxX = shape.maxX + wrapF
                        if (sMaxX < visMinX || sMinX > visMaxX || shape.maxY < visMinY || shape.minY > visMaxY) {
                            continue
                        }
                        if ((sMaxX - sMinX) * wPx < 1.3f && (shape.maxY - shape.minY) * wPx < 1.3f) {
                            continue
                        }
                        buildMercatorPath(reusablePath, shape, wrapF, centerX, centerY, wPx, hW, hH, closed = true)
                        drawPath(reusablePath, color = palette.landFill)
                        drawPath(reusablePath, color = palette.coastlineStroke, style = coastStroke)
                    }

                    // Major lakes (skip tiny lakes at wide global zoom)
                    if (zoom >= 2.0f) {
                        for (shape in map.lakePolygons) {
                            val sMinX = shape.minX + wrapF
                            val sMaxX = shape.maxX + wrapF
                            if (sMaxX < visMinX || sMinX > visMaxX || shape.maxY < visMinY || shape.minY > visMaxY) {
                                continue
                            }
                            if ((sMaxX - sMinX) * wPx < 2.2f && (shape.maxY - shape.minY) * wPx < 2.2f) {
                                continue
                            }
                            buildMercatorPath(reusablePath, shape, wrapF, centerX, centerY, wPx, hW, hH, closed = true)
                            drawPath(reusablePath, color = palette.lakeFill)
                            drawPath(reusablePath, color = palette.lakeStroke, style = lakeStroke)
                        }
                    }

                    // Subtle major rivers & tributaries
                    if (zoom >= 2.2f) {
                        val rColor = palette.riverStroke.copy(alpha = palette.riverStroke.alpha * riverAlpha)
                        for (shape in map.riverLines) {
                            val sMinX = shape.minX + wrapF
                            val sMaxX = shape.maxX + wrapF
                            if (sMaxX < visMinX || sMinX > visMaxX || shape.maxY < visMinY || shape.minY > visMaxY) {
                                continue
                            }
                            if ((sMaxX - sMinX) * wPx < 5f && (shape.maxY - shape.minY) * wPx < 5f) {
                                continue
                            }
                            buildMercatorPath(reusablePath, shape, wrapF, centerX, centerY, wPx, hW, hH, closed = false)
                            drawPath(reusablePath, color = rColor, style = riverStroke)
                        }
                    }
                }

                // Subtle reference city anchors with automatic collision decluttering
                drawReferenceCities(
                    cities = map.cities,
                    isEnglish = strings.isEnglish,
                    zoom = zoom,
                    centerX = centerX,
                    centerY = centerY,
                    worldPixels = wPx,
                    pinOffsets = pinScreenPositions.map { it.second },
                    dotColor = palette.refCityDot,
                    textPaint = refCityTextPaint
                )
            }
        }

        // 2. Interactive AQI station pins anchored at exact geographic coordinates
        pinScreenPositions.forEach { (pin, pos) ->
            val padPx = with(density) { 90.dp.toPx() }
            if (pos.x < -padPx || pos.x > canvasSize.width + padPx ||
                pos.y < -padPx || pos.y > canvasSize.height + padPx
            ) {
                return@forEach
            }
            val isSelected = pin.key == selectedPinKey
            OfflineMapAqiPin(
                pin = pin,
                palette = uiState.aqiColorPalette,
                selected = isSelected,
                anchor = pos,
                onClick = {
                    selectedPinKey = pin.key
                    centerX = OfflineMapProjection.lonToMercatorX(pin.longitude)
                    centerY = OfflineMapProjection.clampCenterY(
                        OfflineMapProjection.latToMercatorY(pin.latitude),
                        canvasSize.height.toFloat(),
                        worldPixels
                    )
                },
                modifier = Modifier.zIndex(if (isSelected) 3f else if (pin.isCurrentLocation) 2f else 1f)
            )
        }

        // 3. Top-left hint only when no pins or missing coordinates
        if (mapData.pins.isEmpty() || mapData.missingCoordCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                color = palette.controlBg,
                border = BorderStroke(0.8.dp, palette.controlBorder),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = if (mapData.pins.isEmpty()) {
                        strings.mapNoCoordHint
                    } else {
                        strings.mapMissingCoordHint(mapData.missingCoordCount)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.controlFg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // 4. Top-right sleek frosted action controls (Refresh + Fit All)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = palette.controlBg,
                border = BorderStroke(0.8.dp, palette.controlBorder),
                shadowElevation = 3.dp
            ) {
                IconButton(
                    onClick = onRefreshAllFavorites,
                    enabled = uiState.favorites.isNotEmpty() && !uiState.isRefreshingFavorites,
                    modifier = Modifier.size(38.dp)
                ) {
                    if (uiState.isRefreshingFavorites) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = strings.mapRefreshAll,
                            tint = palette.controlFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(19.dp),
                color = palette.controlBg,
                border = BorderStroke(0.8.dp, palette.controlBorder),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(19.dp))
                    .clickable(enabled = mapData.pins.isNotEmpty()) { fitAllPins() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = palette.controlFg,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.mapFitAll,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = palette.controlFg
                    )
                }
            }
        }

        // 5. Dynamic metric/imperial scale bar (bottom-right, lifts cleanly above detail card)
        if (scaleBarSpec != null) {
            val bottomOffset = if (selectedPin != null) 186.dp else 14.dp
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomOffset),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = scaleBarSpec.label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.scaleBarColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                val barWidthDp = with(density) { scaleBarSpec.widthPx.toDp() }
                Canvas(
                    modifier = Modifier
                        .width(barWidthDp)
                        .height(5.dp)
                ) {
                    val strokeW = 1.4.dp.toPx()
                    val yBottom = size.height - strokeW / 2f
                    drawLine(palette.scaleBarColor, Offset(0f, 0f), Offset(0f, yBottom), strokeW)
                    drawLine(palette.scaleBarColor, Offset(size.width, 0f), Offset(size.width, yBottom), strokeW)
                    drawLine(palette.scaleBarColor, Offset(0f, yBottom), Offset(size.width, yBottom), strokeW)
                }
            }
        }

        // 6. Bottom floating detail card when a station bubble is tapped
        if (selectedPin != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(0.8.dp, palette.controlBorder),
                colors = CardDefaults.cardColors(
                    containerColor = ext.cardBg.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AqiBadge(aqi = selectedPin.aqi, palette = uiState.aqiColorPalette)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedPin.isCurrentLocation) {
                                    "${selectedPin.fullName} (${strings.currentLocationTag})"
                                } else {
                                    selectedPin.fullName
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = buildString {
                                append(strings.aqiLevelLabel(selectedPin.level))
                                append(" · ")
                                append(strings.standardShort(uiState.aqiStandard))
                                if (!selectedPin.updatedAt.isNullOrBlank()) {
                                    append(" · ")
                                    append(selectedPin.updatedAt)
                                }
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { selectedPinKey = null }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = strings.close,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { onSelectStation(selectedPin.stationId) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(strings.mapViewDetails)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineMapAqiPin(
    pin: MapStationPin,
    palette: AqiColorPalette,
    selected: Boolean,
    anchor: Offset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AqiColorResolver.resolve(pin.level, palette)
    val bgColor = Color(colors.bgArgb)
    val fgColor = Color(colors.fgArgb)
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }

    // Anchor bottom-center of pin assembly right on the exact geographic coordinate
    val offsetX = (anchor.x - measuredSize.width / 2f).roundToInt()
    val offsetY = (anchor.y - measuredSize.height).roundToInt()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .onSizeChanged { measuredSize = it }
            .offset { IntOffset(offsetX, offsetY) }
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = bgColor,
            border = BorderStroke(
                width = if (selected) 2.2.dp else 1.3.dp,
                color = Color.White.copy(alpha = if (selected) 0.98f else 0.85f)
            ),
            shadowElevation = if (selected) 7.dp else 3.dp
        ) {
            Text(
                text = "${pin.shortName} · ${pin.aqi?.toString() ?: "—"}",
                color = fgColor,
                fontSize = if (selected) 12.5.sp else 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        // Small pointer stem + dot (or GPS blue halo for current location)
        if (pin.isCurrentLocation) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .background(Color(0x452D9CFF), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(Color.White, CircleShape)
                        .padding(1.5.dp)
                        .background(Color(0xFF1A84F8), CircleShape)
                )
            }
        } else {
            Canvas(modifier = Modifier.size(width = 10.dp, height = 7.dp)) {
                val p = Path().apply {
                    moveTo(size.width * 0.2f, 0f)
                    lineTo(size.width * 0.8f, 0f)
                    lineTo(size.width * 0.5f, size.height)
                    close()
                }
                drawPath(p, color = bgColor)
            }
        }
    }
}

private fun buildMercatorPath(
    path: Path,
    shape: MercatorShape,
    wrapOffset: Float,
    centerX: Float,
    centerY: Float,
    worldPixels: Float,
    halfW: Float,
    halfH: Float,
    closed: Boolean
) {
    path.reset()
    val xs = shape.xs
    val ys = shape.ys
    val n = xs.size
    if (n == 0) return
    var lastX = (xs[0] + wrapOffset - centerX) * worldPixels + halfW
    var lastY = (ys[0] - centerY) * worldPixels + halfH
    path.moveTo(lastX, lastY)
    val lastIdx = n - 1
    for (i in 1 until n) {
        val sx = (xs[i] + wrapOffset - centerX) * worldPixels + halfW
        val sy = (ys[i] - centerY) * worldPixels + halfH
        // Screen-space vertex decimation keeps 1:10m Ultra silky-smooth 60fps at globe zoom
        // while preserving full 400m geometry detail when zoomed in.
        if (i == lastIdx || abs(sx - lastX) + abs(sy - lastY) >= 1.5f) {
            path.lineTo(sx, sy)
            lastX = sx
            lastY = sy
        }
    }
    if (closed) {
        path.close()
    }
}

private fun DrawScope.drawGraticule(
    centerX: Float,
    centerY: Float,
    worldPixels: Float,
    visMinX: Float,
    visMaxX: Float,
    visMinY: Float,
    visMaxY: Float,
    lineColor: Color
) {
    val visibleLonSpan = ((visMaxX - visMinX) * 360.0).coerceIn(0.5, 360.0)
    val step = OfflineMapProjection.graticuleStepDegrees(visibleLonSpan)
    val strokeW = 0.65.dp.toPx()
    val halfW = size.width / 2f
    val halfH = size.height / 2f

    // Vertical longitude meridians
    val minLon = visMinX * 360.0 - 180.0
    val maxLon = visMaxX * 360.0 - 180.0
    val firstLon = ceil(minLon / step) * step
    var lon = firstLon
    while (lon <= maxLon) {
        val mx = ((lon + 180.0) / 360.0).toFloat()
        val sx = (mx - centerX) * worldPixels + halfW
        if (sx in 0f..size.width) {
            drawLine(lineColor, Offset(sx, 0f), Offset(sx, size.height), strokeW)
        }
        lon += step
    }

    // Horizontal latitude parallels
    val northLat = OfflineMapProjection.mercatorYToLat(visMinY).coerceIn(-80.0, 82.0)
    val southLat = OfflineMapProjection.mercatorYToLat(visMaxY).coerceIn(-80.0, 82.0)
    val firstLat = ceil(southLat / step) * step
    var lat = firstLat
    while (lat <= northLat) {
        val my = OfflineMapProjection.latToMercatorY(lat)
        val sy = (my - centerY) * worldPixels + halfH
        if (sy in 0f..size.height) {
            drawLine(lineColor, Offset(0f, sy), Offset(size.width, sy), strokeW)
        }
        lat += step
    }
}

private fun DrawScope.drawReferenceCities(
    cities: List<ReferenceCity>,
    isEnglish: Boolean,
    zoom: Float,
    centerX: Float,
    centerY: Float,
    worldPixels: Float,
    pinOffsets: List<Offset>,
    dotColor: Color,
    textPaint: Paint
) {
    val maxTier = when {
        zoom >= 36.0f -> 5
        zoom >= 14.0f -> 4
        zoom >= 6.0f -> 3
        zoom >= 3.0f -> 2
        zoom >= 1.7f -> 1
        else -> 0
    }
    if (maxTier == 0) return

    val halfW = size.width / 2f
    val halfH = size.height / 2f
    val dotRadius = 2.0.dp.toPx()
    val pinExclusionRadius = 54.dp.toPx()
    val minLabelSpacingX = 62.dp.toPx()
    val minLabelSpacingY = 22.dp.toPx()
    val textOffsetX = 4.5.dp.toPx()
    val textOffsetY = 3.5.dp.toPx()

    val placed = ArrayList<Offset>(28)
    val nativeCanvas = drawContext.canvas.nativeCanvas

    for (city in cities) {
        // Cities are pre-sorted by tier ascending, so we can stop early once past maxTier
        if (city.tier > maxTier) break
        if (placed.size >= 26) break

        var dx = city.mercatorX - centerX
        if (dx > 0.5f) dx -= 1f
        if (dx < -0.5f) dx += 1f
        val sx = dx * worldPixels + halfW
        val sy = (city.mercatorY - centerY) * worldPixels + halfH

        if (sx < 18f || sx > size.width - 48f || sy < 48f || sy > size.height - 48f) continue

        // Suppress reference label near any active user AQI bubble
        var tooCloseToPin = false
        for (pinPos in pinOffsets) {
            if (hypot(sx - pinPos.x, sy - (pinPos.y - 14f)) < pinExclusionRadius) {
                tooCloseToPin = true
                break
            }
        }
        if (tooCloseToPin) continue

        // Mutual declutter among reference cities
        var collides = false
        for (prev in placed) {
            if (abs(sx - prev.x) < minLabelSpacingX && abs(sy - prev.y) < minLabelSpacingY) {
                collides = true
                break
            }
        }
        if (collides) continue

        placed.add(Offset(sx, sy))
        drawCircle(color = dotColor, radius = dotRadius, center = Offset(sx, sy))
        nativeCanvas.drawText(city.label(isEnglish), sx + textOffsetX, sy + textOffsetY, textPaint)
    }
}
