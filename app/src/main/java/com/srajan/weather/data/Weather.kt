package com.srajan.weather.data

import kotlinx.serialization.Serializable

@Serializable
data class City(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

@Serializable
data class Hour(val time: String, val temperature: Double, val code: Int)

@Serializable
data class Day(val date: String, val code: Int, val low: Double, val high: Double, val rainChance: Int?)

@Serializable
data class Weather(
    val city: City,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val windKmh: Double,
    val code: Int,
    val isDay: Boolean,
    val observedAt: String,
    val hours: List<Hour>,
    val days: List<Day>,
)

/** WMO weather codes, grouped the way the app shows them. */
enum class Sky(val label: String, val symbol: String) {
    CLEAR("Clear", "☀️"),
    CLOUDY("Cloudy", "☁️"),
    FOG("Fog", "🌫️"),
    RAIN("Rain", "🌧️"),
    SNOW("Snow", "❄️"),
    STORM("Thunderstorm", "⛈️"),
    UNKNOWN("Unknown", "–");

    companion object {
        fun of(code: Int): Sky = when (code) {
            0, 1 -> CLEAR
            2, 3 -> CLOUDY
            45, 48 -> FOG
            in 51..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            in 95..99 -> STORM
            else -> UNKNOWN
        }
    }
}
