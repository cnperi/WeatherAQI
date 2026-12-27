package com.weatheraqi.app.data.remote

import com.weatheraqi.app.data.model.WeatherMetrics
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface WeatherEnricher {
    suspend fun fetchWeather(latitude: Double, longitude: Double): WeatherMetrics?
}

@Serializable
internal data class OpenMeteoResponseDto(
    val current: OpenMeteoCurrentDto? = null
)

@Serializable
internal data class OpenMeteoCurrentDto(
    @SerialName("temperature_2m")
    val temperature2m: Double? = null,
    @SerialName("relative_humidity_2m")
    val relativeHumidity2m: Double? = null,
    @SerialName("surface_pressure")
    val surfacePressure: Double? = null,
    @SerialName("wind_speed_10m")
    val windSpeed10m: Double? = null,
    @SerialName("wind_direction_10m")
    val windDirection10m: Double? = null,
    @SerialName("weather_code")
    val weatherCode: Int? = null
)

class OpenMeteoWeatherEnricher(
    private val api: OpenMeteoApiService,
    private val json: Json = WaqiParser.defaultJson()
) : WeatherEnricher {

    override suspend fun fetchWeather(latitude: Double, longitude: Double): WeatherMetrics? {
        val response = try {
            api.getCurrentWeather(latitude = latitude, longitude = longitude)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }

        if (!response.isSuccessful) {
            response.errorBody()?.close()
            return null
        }

        val raw = try {
            response.body()?.use { it.string() }.orEmpty()
        } catch (_: Exception) {
            return null
        }
        if (raw.isBlank()) return null

        val dto = try {
            json.decodeFromString(OpenMeteoResponseDto.serializer(), raw)
        } catch (_: SerializationException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }

        val current = dto.current ?: return null
        if (current.temperature2m == null &&
            current.relativeHumidity2m == null &&
            current.surfacePressure == null &&
            current.windSpeed10m == null
        ) {
            return null
        }

        return WeatherMetrics(
            temperatureC = current.temperature2m,
            humidityPercent = current.relativeHumidity2m,
            pressureHpa = current.surfacePressure,
            windMs = current.windSpeed10m,
            windDirectionDeg = current.windDirection10m,
            weatherCode = current.weatherCode,
            source = SOURCE_NAME
        )
    }

    companion object {
        const val SOURCE_NAME = "Open-Meteo"
    }
}
