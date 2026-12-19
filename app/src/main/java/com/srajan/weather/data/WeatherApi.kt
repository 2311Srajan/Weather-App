package com.srajan.weather.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Open-Meteo. Free for non-commercial use and needs no API key. */
interface ForecastApi {
    @GET(
        "v1/forecast?timezone=auto&forecast_days=7&forecast_hours=24" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code,is_day" +
            "&hourly=temperature_2m,weather_code" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
    )
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
    ): ForecastDto
}

interface GeocodingApi {
    @GET("v1/search?count=6&language=en&format=json")
    suspend fun search(@Query("name") name: String): CitiesDto
}

@Serializable
data class CitiesDto(val results: List<CityDto> = emptyList())

@Serializable
data class CityDto(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val admin1: String? = null,
    val country: String? = null,
) {
    fun toCity() = City(name, listOfNotNull(admin1, country).joinToString(", "), latitude, longitude)
}

@Serializable
data class ForecastDto(val current: CurrentDto, val hourly: HourlyDto, val daily: DailyDto) {
    fun toWeather(city: City) = Weather(
        city = city,
        temperature = current.temperature,
        feelsLike = current.feelsLike,
        humidity = current.humidity,
        windKmh = current.wind,
        code = current.code,
        isDay = current.isDay == 1,
        observedAt = current.time,
        hours = hourly.time.indices.map { Hour(hourly.time[it], hourly.temperature[it], hourly.code[it]) },
        days = daily.time.indices.map {
            Day(daily.time[it], daily.code[it], daily.low[it], daily.high[it], daily.rainChance[it])
        },
    )
}

@Serializable
data class CurrentDto(
    val time: String,
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("apparent_temperature") val feelsLike: Double,
    @SerialName("relative_humidity_2m") val humidity: Int,
    @SerialName("wind_speed_10m") val wind: Double,
    @SerialName("weather_code") val code: Int,
    @SerialName("is_day") val isDay: Int,
)

@Serializable
data class HourlyDto(
    val time: List<String>,
    @SerialName("temperature_2m") val temperature: List<Double>,
    @SerialName("weather_code") val code: List<Int>,
)

@Serializable
data class DailyDto(
    val time: List<String>,
    @SerialName("weather_code") val code: List<Int>,
    @SerialName("temperature_2m_max") val high: List<Double>,
    @SerialName("temperature_2m_min") val low: List<Double>,
    @SerialName("precipitation_probability_max") val rainChance: List<Int?>,
)
