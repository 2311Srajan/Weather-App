package com.srajan.weather

import com.srajan.weather.data.City
import com.srajan.weather.data.Failure
import com.srajan.weather.data.Weather
import com.srajan.weather.data.WeatherException
import com.srajan.weather.data.WeatherRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    private val repository = FakeRepository()

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `first launch shows loading, then the forecast`() = runTest {
        val viewModel = WeatherViewModel(repository)
        runCurrent()
        assertEquals(Forecast.Loading, viewModel.state.value.forecast)
        advanceUntilIdle()
        assertEquals(Forecast.Loaded(weather(INDORE)), viewModel.state.value.forecast)
    }

    @Test fun `a failed first load can be retried`() = runTest {
        repository.failure = Failure.OFFLINE
        val viewModel = WeatherViewModel(repository)
        advanceUntilIdle()
        assertEquals(Forecast.Failed(Failure.OFFLINE), viewModel.state.value.forecast)

        repository.failure = null
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(Forecast.Loaded(weather(INDORE)), viewModel.state.value.forecast)
    }

    @Test fun `offline launch keeps the saved forecast and says why`() = runTest {
        repository.saved = weather(BHOPAL)
        repository.failure = Failure.OFFLINE
        val viewModel = WeatherViewModel(repository)
        advanceUntilIdle()
        assertEquals(
            Forecast.Loaded(weather(BHOPAL), refreshFailure = Failure.OFFLINE),
            viewModel.state.value.forecast,
        )
    }

    @Test fun `tapping refresh twice sends one request`() = runTest {
        val viewModel = WeatherViewModel(repository)
        advanceUntilIdle()
        viewModel.refresh()
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(2, repository.fetched.size) // The first load and one refresh.
    }

    @Test fun `a new city cancels the old request`() = runTest {
        val viewModel = WeatherViewModel(repository)
        runCurrent() // Indore is still loading.
        viewModel.selectCity(BHOPAL)
        advanceUntilIdle()
        assertEquals(Forecast.Loaded(weather(BHOPAL)), viewModel.state.value.forecast)
    }

    @Test fun `fast typing sends one search`() = runTest {
        val viewModel = WeatherViewModel(repository)
        listOf("Bh", "Bho", "Bhop").forEach {
            viewModel.onQueryChange(it)
            advanceTimeBy(100)
        }
        advanceUntilIdle()
        assertEquals(listOf("Bhop"), repository.searched)
        assertEquals(Search.Found(listOf(BHOPAL)), viewModel.state.value.search)
    }

    @Test fun `clearing the search stops it`() = runTest {
        val viewModel = WeatherViewModel(repository)
        viewModel.onQueryChange("Bhopal")
        viewModel.onQueryChange("")
        advanceUntilIdle()
        assertTrue(repository.searched.isEmpty())
        assertEquals(Search.Idle, viewModel.state.value.search)
    }

    private class FakeRepository : WeatherRepository {
        var saved: Weather? = null
        var failure: Failure? = null
        val fetched = mutableListOf<City>()
        val searched = mutableListOf<String>()

        override suspend fun saved() = saved

        override suspend fun fetch(city: City): Weather {
            fetched += city
            delay(500)
            failure?.let { throw WeatherException(it, IOException()) }
            return weather(city)
        }

        override suspend fun search(name: String): List<City> {
            searched += name
            return listOf(BHOPAL)
        }
    }

    private companion object {
        val INDORE = WeatherViewModel.DEFAULT_CITY
        val BHOPAL = City("Bhopal", "Madhya Pradesh, India", 23.25, 77.4)

        fun weather(city: City) =
            Weather(city, 21.4, 20.0, 60, 8.0, 0, true, "2026-12-19T12:00", emptyList(), emptyList())
    }
}
