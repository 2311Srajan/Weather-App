package com.srajan.weather

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.srajan.weather.data.City
import com.srajan.weather.data.Failure
import com.srajan.weather.data.Weather
import com.srajan.weather.ui.WeatherScreen
import com.srajan.weather.ui.WeatherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WeatherScreenTest {

    @get:Rule val compose = createComposeRule()
    private var refreshes = 0
    private var selected: City? = null

    @Test fun loadingIsAnnounced() {
        show(WeatherUiState())
        compose.onNodeWithContentDescription("Loading weather").assertIsDisplayed()
    }

    @Test fun errorCanBeRetried() {
        show(WeatherUiState(forecast = Forecast.Failed(Failure.OFFLINE)))
        compose.onNodeWithText("No internet connection.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, refreshes)
    }

    @Test fun oldForecastStaysWhenRefreshFails() {
        show(WeatherUiState(forecast = Forecast.Loaded(WEATHER, refreshFailure = Failure.TIMEOUT)))
        compose.onNodeWithText("21°").assertIsDisplayed()
        compose.onNodeWithText("The connection is too slow.", substring = true).assertIsDisplayed()
    }

    @Test fun adviceShowsForAFreshForecast() {
        show(WeatherUiState(forecast = Forecast.Loaded(WEATHER)))
        compose.onNodeWithText("1° colder than the actual temperature").assertIsDisplayed()
        compose.onNodeWithText(ADVICE).assertIsDisplayed()
    }

    @Test fun adviceIsHiddenForAnOldForecast() {
        show(WeatherUiState(forecast = Forecast.Loaded(WEATHER, refreshFailure = Failure.OFFLINE)))
        compose.onNodeWithText("Feels like").assertIsDisplayed()
        compose.onNodeWithText(ADVICE).assertDoesNotExist()
    }

    @Test fun searchWithNoMatchSaysSo() {
        show(WeatherUiState(query = "zzzz", search = Search.Found(emptyList())))
        compose.onNodeWithText("No city found. Check the spelling.").assertIsDisplayed()
    }

    @Test fun tappingACitySelectsIt() {
        show(WeatherUiState(query = "Bho", search = Search.Found(listOf(BHOPAL))))
        compose.onNodeWithText("Bhopal").performClick()
        assertEquals(BHOPAL, selected)
    }

    private fun show(state: WeatherUiState) = compose.setContent {
        WeatherTheme { WeatherScreen(state, {}, { selected = it }, { refreshes++ }) }
    }

    private companion object {
        const val ADVICE = "A bit cool. Carry a light jacket."
        val BHOPAL = City("Bhopal", "Madhya Pradesh, India", 23.25, 77.4)
        val WEATHER = Weather(BHOPAL, 21.4, 20.0, 60, 8.0, 0, true, "2026-12-19T12:00", emptyList(), emptyList())
    }
}
