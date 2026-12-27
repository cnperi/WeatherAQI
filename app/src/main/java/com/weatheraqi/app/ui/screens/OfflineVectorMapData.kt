package com.weatheraqi.app.ui.screens

import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sinh
import kotlin.math.tan

/**
 * Pre-projected Web Mercator polyline or polygon in normalized [0, 1] world coordinates.
 */
class MercatorShape(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val xs: FloatArray,
    val ys: FloatArray
)

data class ReferenceCity(
    val nameZh: String,
    val nameEn: String,
    val mercatorX: Float,
    val mercatorY: Float,
    val tier: Int
) {
    fun label(isEnglish: Boolean): String = if (isEnglish) nameEn else nameZh
}

data class OfflineVectorMapData(
    val landPolygons: List<MercatorShape>,
    val lakePolygons: List<MercatorShape>,
    val riverLines: List<MercatorShape>,
    val cities: List<ReferenceCity>
)

data class OfflineMapViewport(
    val centerX: Float,
    val centerY: Float,
    val zoom: Float
)

data class MapScaleBarSpec(
    val widthPx: Float,
    val label: String
)

object OfflineMapProjection {
    private const val MIN_LAT = -60.0
    private const val MAX_LAT = 84.0
    private const val EARTH_CIRCUMFERENCE_METERS = 40_075_016.686
    private const val METERS_PER_MILE = 1_609.344
    const val MIN_ZOOM = 1.0f
    // Supports zooming smoothly down to a 5 km (and 2 km at higher latitudes) scale bar
    const val MAX_ZOOM = 1600.0f

    fun lonToMercatorX(lon: Double): Float {
        val clamped = lon.coerceIn(-180.0, 180.0)
        return ((clamped + 180.0) / 360.0).toFloat()
    }

    fun latToMercatorY(lat: Double): Float {
        val clamped = lat.coerceIn(-82.0, MAX_LAT)
        val rad = Math.toRadians(clamped)
        val mercN = ln(tan(rad) + 1.0 / cos(rad))
        return ((1.0 - mercN / PI) / 2.0).toFloat().coerceIn(0f, 1f)
    }

    fun mercatorXToLon(mx: Float): Double = (mx.toDouble() * 360.0) - 180.0

    fun mercatorYToLat(my: Float): Double {
        val clamped = my.toDouble().coerceIn(0.0001, 0.9999)
        return Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * clamped))))
    }

    fun wrapMercatorX(mx: Float): Float {
        var x = mx % 1f
        if (x < 0f) x += 1f
        return x
    }

    fun clampCenterY(my: Float, viewportHeightPx: Float, worldPixels: Float): Float {
        if (worldPixels <= 0f) return 0.5f
        val halfSpan = (viewportHeightPx / 2f) / worldPixels
        val northBound = latToMercatorY(MAX_LAT)
        val southBound = latToMercatorY(MIN_LAT)
        val minY = (northBound + halfSpan).coerceAtMost(0.5f)
        val maxY = (southBound - halfSpan).coerceAtLeast(0.5f)
        return if (minY >= maxY) (northBound + southBound) / 2f else my.coerceIn(minY, maxY)
    }

    fun computeFitViewport(
        pins: List<MapStationPin>,
        viewportWidthPx: Float,
        viewportHeightPx: Float
    ): OfflineMapViewport {
        if (pins.isEmpty() || viewportWidthPx <= 1f || viewportHeightPx <= 1f) {
            return OfflineMapViewport(
                centerX = lonToMercatorX(108.0),
                centerY = latToMercatorY(34.0),
                zoom = 5.5f
            )
        }
        val baseWorldPx = max(viewportWidthPx, 1f)
        if (pins.size == 1) {
            val pin = pins[0]
            return OfflineMapViewport(
                centerX = lonToMercatorX(pin.longitude),
                centerY = latToMercatorY(pin.latitude),
                zoom = 40f.coerceIn(MIN_ZOOM, MAX_ZOOM)
            )
        }

        val xs = pins.map { lonToMercatorX(it.longitude) }
        val ys = pins.map { latToMercatorY(it.latitude) }

        val sortedXs = xs.sorted()
        var maxGap = 0f
        var gapIndex = -1
        for (i in sortedXs.indices) {
            val next = if (i + 1 < sortedXs.size) sortedXs[i + 1] else sortedXs[0] + 1f
            val gap = next - sortedXs[i]
            if (gap > maxGap) {
                maxGap = gap
                gapIndex = i
            }
        }
        val spanX = (1f - maxGap).coerceAtLeast(0.002f)
        val startX = if (gapIndex + 1 < sortedXs.size) sortedXs[gapIndex + 1] else sortedXs[0]
        val centerX = wrapMercatorX(startX + spanX / 2f)

        val minY = ys.min()
        val maxY = ys.max()
        val spanY = (maxY - minY).coerceAtLeast(0.002f)
        val centerY = (minY + maxY) / 2f

        val usableW = viewportWidthPx * 0.64f
        val usableH = viewportHeightPx * 0.56f
        val zoomX = usableW / (spanX * baseWorldPx)
        val zoomY = usableH / (spanY * baseWorldPx)
        val zoom = min(zoomX, zoomY).coerceIn(MIN_ZOOM, 120f)

        val worldPixels = baseWorldPx * zoom
        return OfflineMapViewport(
            centerX = centerX,
            centerY = clampCenterY(centerY, viewportHeightPx, worldPixels),
            zoom = zoom
        )
    }

    fun computeScaleBar(
        centerLat: Double,
        worldPixels: Float,
        minBarPx: Float,
        maxBarPx: Float,
        isImperial: Boolean
    ): MapScaleBarSpec {
        val safeCos = cos(Math.toRadians(centerLat.coerceIn(-80.0, 80.0))).coerceAtLeast(0.15)
        val metersPerPixel = (EARTH_CIRCUMFERENCE_METERS * safeCos) / worldPixels.coerceAtLeast(1f)
        val unitMeters = if (isImperial) METERS_PER_MILE else 1000.0
        val unitSuffix = if (isImperial) "mi" else "km"
        val candidates = doubleArrayOf(
            1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0
        )

        var chosen = candidates.first()
        var chosenPx = (chosen * unitMeters / metersPerPixel).toFloat()
        for (value in candidates) {
            val px = (value * unitMeters / metersPerPixel).toFloat()
            if (px in minBarPx..maxBarPx) {
                chosen = value
                chosenPx = px
            } else if (px > maxBarPx && chosenPx < minBarPx) {
                chosen = value
                chosenPx = px.coerceAtMost(maxBarPx)
                break
            }
        }
        val intVal = chosen.toInt()
        return MapScaleBarSpec(
            widthPx = chosenPx.coerceIn(minBarPx * 0.7f, maxBarPx),
            label = "$intVal $unitSuffix"
        )
    }

    fun graticuleStepDegrees(visibleLonSpanDeg: Double): Double = when {
        visibleLonSpanDeg > 140.0 -> 30.0
        visibleLonSpanDeg > 70.0 -> 15.0
        visibleLonSpanDeg > 32.0 -> 10.0
        visibleLonSpanDeg > 14.0 -> 5.0
        visibleLonSpanDeg > 6.0 -> 2.0
        visibleLonSpanDeg > 2.5 -> 1.0
        visibleLonSpanDeg > 1.0 -> 0.5
        visibleLonSpanDeg > 0.45 -> 0.2
        visibleLonSpanDeg > 0.20 -> 0.1
        else -> 0.05
    }
}

private fun readZigZagVarInt(dis: DataInputStream): Int {
    var result = 0
    var shift = 0
    while (true) {
        val b = dis.readUnsignedByte()
        result = result or ((b and 0x7F) shl shift)
        if ((b and 0x80) == 0) break
        shift += 7
    }
    return (result ushr 1) xor -(result and 1)
}

fun parseWorldVectorMap(input: InputStream): OfflineVectorMapData {
    val dis = DataInputStream(BufferedInputStream(input, 32 * 1024))
    val magic = ByteArray(4)
    dis.readFully(magic)
    require(
        magic[0] == 'W'.code.toByte() &&
            magic[1] == 'V'.code.toByte() &&
            magic[2] == 'M'.code.toByte() &&
            magic[3] == '2'.code.toByte()
    ) { "Invalid offline vector map header" }

    val scale = dis.readUnsignedShort().toDouble()

    fun readLayer(): List<MercatorShape> {
        val count = dis.readUnsignedShort()
        val list = ArrayList<MercatorShape>(count)
        repeat(count) {
            val minLonQ = dis.readInt().toDouble() / scale
            val maxLonQ = dis.readInt().toDouble() / scale
            val minLatQ = dis.readInt().toDouble() / scale
            val maxLatQ = dis.readInt().toDouble() / scale
            val vertexCount = dis.readUnsignedShort()
            val xs = FloatArray(vertexCount)
            val ys = FloatArray(vertexCount)
            var px = 0
            var py = 0
            for (i in 0 until vertexCount) {
                px += readZigZagVarInt(dis)
                py += readZigZagVarInt(dis)
                xs[i] = OfflineMapProjection.lonToMercatorX(px.toDouble() / scale)
                ys[i] = OfflineMapProjection.latToMercatorY(py.toDouble() / scale)
            }
            val minX = OfflineMapProjection.lonToMercatorX(minLonQ)
            val maxX = OfflineMapProjection.lonToMercatorX(maxLonQ)
            val minY = OfflineMapProjection.latToMercatorY(maxLatQ)
            val maxY = OfflineMapProjection.latToMercatorY(minLatQ)
            list.add(MercatorShape(minX, maxX, minY, maxY, xs, ys))
        }
        return list
    }

    val lands = readLayer()
    val lakes = readLayer()
    val rivers = readLayer()

    val cityCount = dis.readUnsignedShort()
    val cities = ArrayList<ReferenceCity>(cityCount)
    val strBuf = ByteArray(128)
    repeat(cityCount) {
        val lon = dis.readInt().toDouble() / scale
        val lat = dis.readInt().toDouble() / scale
        val tier = dis.readUnsignedByte()
        val zhLen = dis.readUnsignedByte()
        val enLen = dis.readUnsignedByte()
        dis.readFully(strBuf, 0, zhLen)
        val nameZh = String(strBuf, 0, zhLen, Charsets.UTF_8)
        dis.readFully(strBuf, 0, enLen)
        val nameEn = String(strBuf, 0, enLen, Charsets.UTF_8)
        cities.add(
            ReferenceCity(
                nameZh = nameZh,
                nameEn = nameEn,
                mercatorX = OfflineMapProjection.lonToMercatorX(lon),
                mercatorY = OfflineMapProjection.latToMercatorY(lat),
                tier = tier
            )
        )
    }

    return OfflineVectorMapData(
        landPolygons = lands,
        lakePolygons = lakes,
        riverLines = rivers,
        cities = cities
    )
}
