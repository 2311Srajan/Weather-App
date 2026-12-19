package com.srajan.weather

import com.srajan.weather.data.Hour
import com.srajan.weather.data.Weather
import com.srajan.weather.data.feelsLikeNote
import com.srajan.weather.data.weatherAdvice
import org.junit.Assert.assertEquals
import org.junit.Test

class AdviceTest {

    @Test fun `the note compares the numbers on screen`() {
        assertEquals("2° colder than the actual temperature", feelsLikeNote(weather(feelsLike = 15.0, actual = 17.0)))
        assertEquals("5° warmer than the actual temperature", feelsLikeNote(weather(feelsLike = 39.0, actual = 34.0)))
        assertEquals("Same as the actual temperature", feelsLikeNote(weather(feelsLike = 20.4, actual = 19.6)))
    }

    @Test fun `clothing follows the felt temperature, not the real one`() {
        assertEquals(listOf("Cold. Wear a warm jacket."), advice(weather(feelsLike = 15.0, actual = 22.0)))
        assertEquals(listOf("A bit cool. Carry a light jacket."), advice(weather(feelsLike = 16.0)))
        assertEquals(listOf("Hot. Wear light clothes and carry water."), advice(weather(feelsLike = 32.0)))
    }

    @Test fun `rain names the first wet hour`() {
        assertEquals("Rain around 02. Take an umbrella.", advice(weather(codes = listOf(0, 3, 61, 63))).last())
    }

    @Test fun `a later storm beats earlier rain`() {
        assertEquals("Thunderstorm around 03. Stay indoors then.", advice(weather(codes = listOf(61, 61, 61, 95))).last())
    }

    @Test fun `rain after 12 hours is too far away to mention`() {
        assertEquals(1, advice(weather(codes = List(12) { 0 } + 61)).size)
    }

    @Test fun `strong wind is mentioned on a dry day`() {
        assertEquals("Strong wind. Be careful on a two-wheeler.", advice(weather(wind = 40.0)).last())
        assertEquals(1, advice(weather(wind = 39.0)).size)
    }

    private fun advice(weather: Weather) = weatherAdvice(weather) { it.substring(11, 13) }

    private fun weather(
        feelsLike: Double = 25.0,
        actual: Double = 25.0,
        wind: Double = 5.0,
        codes: List<Int> = emptyList(),
    ) = Weather(
        city = WeatherViewModel.DEFAULT_CITY,
        temperature = actual,
        feelsLike = feelsLike,
        humidity = 50,
        windKmh = wind,
        code = 0,
        isDay = true,
        observedAt = "2026-12-20T00:00",
        hours = codes.mapIndexed { i, code -> Hour("2026-12-20T%02d:00".format(i), 20.0, code) },
        days = emptyList(),
    )
}
