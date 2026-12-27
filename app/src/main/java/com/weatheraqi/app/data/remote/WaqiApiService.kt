package com.weatheraqi.app.data.remote

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface WaqiApiService {
    @GET("feed/here/")
    suspend fun getHereFeed(
        @Query("token") token: String
    ): Response<ResponseBody>

    @GET("feed/@{stationId}/")
    suspend fun getStationFeed(
        @Path("stationId") stationId: Int,
        @Query("token") token: String
    ): Response<ResponseBody>

    @GET("feed/geo:{lat};{lng}/")
    suspend fun getGeoFeed(
        @Path("lat") lat: Double,
        @Path("lng") lng: Double,
        @Query("token") token: String
    ): Response<ResponseBody>

    @GET("search/")
    suspend fun searchStations(
        @Query("keyword") keyword: String,
        @Query("token") token: String
    ): Response<ResponseBody>
}

object WaqiNetworkFactory {
    const val DEFAULT_BASE_URL = "https://api.waqi.info/"

    fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun createService(
        baseUrl: String = DEFAULT_BASE_URL,
        okHttpClient: OkHttpClient = defaultOkHttpClient()
    ): WaqiApiService {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(okHttpClient)
            .build()
            .create(WaqiApiService::class.java)
    }
}
