package com.srajan.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.srajan.weather.data.City
import com.srajan.weather.data.Failure
import com.srajan.weather.data.Weather
import com.srajan.weather.data.WeatherException
import com.srajan.weather.data.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Forecast {
    data object Loading : Forecast
    data class Failed(val failure: Failure) : Forecast

    /** [refreshFailure] is set when [weather] is an older forecast that could not be updated. */
    data class Loaded(
        val weather: Weather,
        val refreshing: Boolean = false,
        val refreshFailure: Failure? = null,
    ) : Forecast
}

sealed interface Search {
    data object Idle : Search
    data object Loading : Search
    data class Found(val cities: List<City>) : Search
    data class Failed(val failure: Failure) : Search
}

data class WeatherUiState(
    val query: String = "",
    val search: Search = Search.Idle,
    val forecast: Forecast = Forecast.Loading,
)

class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {

    private val _state = MutableStateFlow(WeatherUiState())
    val state = _state.asStateFlow()

    private var city = DEFAULT_CITY
    private var forecastJob: Job? = null
    private var searchJob: Job? = null

    init {
        forecastJob = viewModelScope.launch {
            // Show the saved forecast at once, then replace it with a fresh one.
            repository.saved()?.let { saved ->
                city = saved.city
                _state.update { it.copy(forecast = Forecast.Loaded(saved)) }
            }
            loadForecast()
        }
    }

    /** Used by Retry and by the refresh button. */
    fun refresh() {
        if (forecastJob?.isActive == true) return // One request at a time.
        forecastJob = viewModelScope.launch { loadForecast() }
    }

    fun selectCity(selected: City) {
        searchJob?.cancel()
        forecastJob?.cancel() // The old city's answer must not land on the new one.
        city = selected
        _state.update { WeatherUiState(forecast = Forecast.Loading) }
        forecastJob = viewModelScope.launch { loadForecast() }
    }

    fun onQueryChange(query: String) {
        searchJob?.cancel()
        val name = query.trim()
        if (name.length < 2) {
            _state.update { it.copy(query = query, search = Search.Idle) }
            return
        }
        _state.update { it.copy(query = query, search = Search.Loading) }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DELAY_MS) // Wait for a pause in typing.
            val result = try {
                Search.Found(repository.search(name))
            } catch (e: WeatherException) {
                Search.Failed(e.failure)
            }
            _state.update { it.copy(search = result) }
        }
    }

    private suspend fun loadForecast() {
        val shown = (_state.value.forecast as? Forecast.Loaded)?.weather
        _state.update {
            it.copy(forecast = if (shown == null) Forecast.Loading else Forecast.Loaded(shown, refreshing = true))
        }
        val result = try {
            Forecast.Loaded(repository.fetch(city))
        } catch (e: WeatherException) {
            if (shown == null) Forecast.Failed(e.failure) else Forecast.Loaded(shown, refreshFailure = e.failure)
        }
        _state.update { it.copy(forecast = result) }
    }

    companion object {
        const val SEARCH_DELAY_MS = 350L
        val DEFAULT_CITY = City("Indore", "Madhya Pradesh, India", 22.7179, 75.8333)
    }
}
