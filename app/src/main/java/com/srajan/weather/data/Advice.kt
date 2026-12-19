package com.srajan.weather.data

import kotlin.math.abs
import kotlin.math.roundToInt

private const val HOURS_AHEAD = 12
private const val STRONG_WIND_KMH = 40

/** One line comparing the felt temperature with the measured one. */
fun feelsLikeNote(weather: Weather): String {
    // Compare the rounded numbers, because those are the ones on screen.
    val difference = weather.feelsLike.roundToInt() - weather.temperature.roundToInt()
    return when {
        difference == 0 -> "Same as the actual temperature"
        difference > 0 -> "${abs(difference)}° warmer than the actual temperature"
        else -> "${abs(difference)}° colder than the actual temperature"
    }
}

/**
 * What to wear, then the most serious thing to plan for in the next 12 hours.
 * [formatHour] turns an API time such as 2026-12-19T22:00 into text for the screen.
 */
fun weatherAdvice(weather: Weather, formatHour: (String) -> String): List<String> =
    listOfNotNull(clothing(weather.feelsLike.roundToInt()), warning(weather, formatHour))

private fun clothing(feelsLike: Int) = when {
    feelsLike >= 40 -> "Very hot. Stay in the shade and drink plenty of water."
    feelsLike >= 32 -> "Hot. Wear light clothes and carry water."
    feelsLike >= 21 -> "Comfortable. Light clothes are enough."
    feelsLike >= 16 -> "A bit cool. Carry a light jacket."
    feelsLike >= 8 -> "Cold. Wear a warm jacket."
    else -> "Very cold. Wear a heavy jacket and cover your ears."
}

private fun warning(weather: Weather, formatHour: (String) -> String): String? {
    val ahead = weather.hours.take(HOURS_AHEAD)
    fun first(sky: Sky) = ahead.firstOrNull { Sky.of(it.code) == sky }?.let { formatHour(it.time) }

    first(Sky.STORM)?.let { return "Thunderstorm around $it. Stay indoors then." }
    first(Sky.SNOW)?.let { return "Snow around $it. Watch for slippery roads." }
    first(Sky.RAIN)?.let { return "Rain around $it. Take an umbrella." }
    if (weather.windKmh >= STRONG_WIND_KMH) return "Strong wind. Be careful on a two-wheeler."
    first(Sky.FOG)?.let { return "Fog around $it. Drive slowly." }
    return null
}
