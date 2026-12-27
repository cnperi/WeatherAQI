package com.weatheraqi.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfflineVectorMapTest {

    @Test
    fun webMercatorProjectionRoundTripsAccurately() {
        val samples = listOf(
            39.9042 to 116.4074, // Beijing
            31.2304 to 121.4737, // Shanghai
            40.7128 to -74.0060, // New York
            51.5074 to -0.1278,  // London
            -33.8688 to 151.2093 // Sydney
        )
        for ((lat, lon) in samples) {
            val mx = OfflineMapProjection.lonToMercatorX(lon)
            val my = OfflineMapProjection.latToMercatorY(lat)
            assertTrue(mx in 0f..1f)
            assertTrue(my in 0f..1f)
            assertEquals(lon, OfflineMapProjection.mercatorXToLon(mx), 0.001)
            assertEquals(lat, OfflineMapProjection.mercatorYToLat(my), 0.001)
        }
    }

    @Test
    fun parsesBundledNaturalEarth10mBinaryMapAndBilingualCities() {
        val candidatePaths = listOf(
            File("src/main/res/raw/world_vector_map.bin"),
            File("app/src/main/res/raw/world_vector_map.bin")
        )
        val file = candidatePaths.firstOrNull { it.isFile }
            ?: error("Could not locate world_vector_map.bin in ${File(".").absolutePath}")

        val map = file.inputStream().use { parseWorldVectorMap(it) }
        assertTrue("Expected >5000 land polygons, got ${map.landPolygons.size}", map.landPolygons.size > 5000)
        assertTrue("Expected >800 lakes, got ${map.lakePolygons.size}", map.lakePolygons.size > 800)
        assertTrue("Expected >2000 rivers, got ${map.riverLines.size}", map.riverLines.size > 2000)
        assertTrue("Expected >3000 cities, got ${map.cities.size}", map.cities.size > 3000)
        assertTrue(map.landPolygons.all { it.xs.size >= 3 && it.minX <= it.maxX && it.minY <= it.maxY })
        assertTrue(map.cities.any { it.nameZh == "东营" && it.nameEn == "Dongying" })
        assertTrue(map.cities.any { it.nameZh == "纽约" && it.nameEn.startsWith("New York") })
    }

    @Test
    fun computesScaleBarDownTo5KmAndImperialMiles() {
        val metric5km = OfflineMapProjection.computeScaleBar(
            centerLat = 37.45,
            worldPixels = 1080f * OfflineMapProjection.MAX_ZOOM,
            minBarPx = 120f,
            maxBarPx = 280f,
            isImperial = false
        )
        assertTrue("Expected <= 5 km at max zoom, got ${metric5km.label}", metric5km.label in setOf("1 km", "2 km", "5 km"))
        assertTrue(metric5km.widthPx in 80f..280f)

        val imperial = OfflineMapProjection.computeScaleBar(
            centerLat = 40.71,
            worldPixels = 1080f * 16f,
            minBarPx = 120f,
            maxBarPx = 280f,
            isImperial = true
        )
        assertTrue(imperial.label.endsWith(" mi"))
        assertTrue(imperial.widthPx in 80f..280f)
    }

    @Test
    fun computesFitViewportForSingleAndMultiplePins() {
        val shanghai = MapStationPin(
            key = "fav_1",
            stationId = 1,
            fullName = "Shanghai",
            shortName = "上海",
            aqi = 68,
            updatedAt = null,
            latitude = 31.2304,
            longitude = 121.4737,
            isCurrentLocation = false
        )
        val beijing = MapStationPin(
            key = "fav_2",
            stationId = 2,
            fullName = "Beijing",
            shortName = "北京",
            aqi = 42,
            updatedAt = null,
            latitude = 39.9042,
            longitude = 116.4074,
            isCurrentLocation = true
        )

        val single = OfflineMapProjection.computeFitViewport(listOf(shanghai), 1080f, 1600f)
        assertEquals(OfflineMapProjection.lonToMercatorX(121.4737), single.centerX, 0.001f)
        assertTrue(single.zoom >= 10f)

        val multi = OfflineMapProjection.computeFitViewport(listOf(shanghai, beijing), 1080f, 1600f)
        assertTrue(multi.zoom in OfflineMapProjection.MIN_ZOOM..OfflineMapProjection.MAX_ZOOM)
        val centerLat = OfflineMapProjection.mercatorYToLat(multi.centerY)
        assertTrue(centerLat in 31.0..40.0)
    }
}
