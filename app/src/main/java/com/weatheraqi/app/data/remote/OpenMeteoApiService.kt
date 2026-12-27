package com.weatheraqi.app.data.remote

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface OpenMeteoApiService {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = DEFAULT_CURRENT_FIELDS,
        @Query("wind_speed_unit") windSpeedUnit: String = "ms"
    ): Response<ResponseBody>

    companion object {
        const val DEFAULT_CURRENT_FIELDS =
            "temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m,weather_code"
    }
}

object OpenMeteoNetworkFactory {
    const val DEFAULT_BASE_URL = "https://api.open-meteo.com/"

    fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    fun createService(
        baseUrl: String = DEFAULT_BASE_URL,
        okHttpClient: OkHttpClient = defaultOkHttpClient()
    ): OpenMeteoApiService {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(okHttpClient)
            .build()
            .create(OpenMeteoApiService::class.java)
    }
}
