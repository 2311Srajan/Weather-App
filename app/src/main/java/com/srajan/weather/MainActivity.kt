package com.srajan.weather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srajan.weather.data.OpenMeteoRepository
import com.srajan.weather.ui.WeatherScreen
import com.srajan.weather.ui.WeatherTheme
import java.io.File

class MainActivity : ComponentActivity() {

    // The ViewModel survives rotation, so turning the phone does not reload the forecast.
    private val viewModel: WeatherViewModel by viewModels {
        val cache = File(applicationContext.filesDir, "forecast.json")
        viewModelFactory { initializer { WeatherViewModel(OpenMeteoRepository(cache)) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        setContent {
            WeatherTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                WeatherScreen(
                    state = state,
                    onQueryChange = viewModel::onQueryChange,
                    onCitySelected = viewModel::selectCity,
                    onRefresh = viewModel::refresh,
                )
            }
        }
    }
}
