package com.srajan.weather.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srajan.weather.Forecast
import com.srajan.weather.Search
import com.srajan.weather.WeatherUiState
import com.srajan.weather.data.City
import com.srajan.weather.data.Day
import com.srajan.weather.data.Failure
import com.srajan.weather.data.Hour
import com.srajan.weather.data.Sky
import com.srajan.weather.data.Weather
import com.srajan.weather.data.feelsLikeNote
import com.srajan.weather.data.weatherAdvice
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Draws [state] and reports taps. It holds no data of its own, so tests can show any state. */
@Composable
fun WeatherScreen(
    state: WeatherUiState,
    onQueryChange: (String) -> Unit,
    onCitySelected: (City) -> Unit,
    onRefresh: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val weather = (state.forecast as? Forecast.Loaded)?.weather
    val sky = skyBrush(weather?.let { Sky.of(it.code) } ?: Sky.CLEAR, weather?.isDay ?: true)

    Column(
        Modifier
            .fillMaxSize()
            .background(sky)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        SearchField(state.query, onQueryChange)
        if (state.search != Search.Idle) {
            SearchResults(state.search) { city ->
                focus.clearFocus()
                onCitySelected(city)
            }
        } else {
            // Fades between loading, error and loaded, but not on every refresh.
            AnimatedContent(
                state.forecast,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                contentKey = { it::class },
                label = "forecast",
            ) { forecast ->
                when (forecast) {
                    Forecast.Loading -> LoadingView()
                    is Forecast.Failed -> ErrorView(forecast.failure, onRefresh)
                    is Forecast.Loaded -> LoadedView(forecast, onRefresh)
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Search city") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        trailingIcon = {
            if (query.isNotEmpty()) TextButton(onClick = { onQueryChange("") }) { Text("Clear") }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Search,
        ),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = Panel,
            focusedContainerColor = Panel,
            unfocusedBorderColor = Color(0x80FFFFFF),
        ),
    )
}

@Composable
private fun SearchResults(search: Search, onSelect: (City) -> Unit) {
    Column(Modifier.padding(top = 12.dp)) {
        when (search) {
            Search.Idle -> Unit
            Search.Loading -> Text("Searching…", Modifier.padding(12.dp))
            is Search.Failed -> Text(message(search.failure), Modifier.padding(12.dp))
            is Search.Found -> if (search.cities.isEmpty()) {
                Text("No city found. Check the spelling.", Modifier.padding(12.dp))
            } else {
                PanelBox {
                    search.cities.forEach { city ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(city) }
                                .heightIn(min = 48.dp)
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(city.name, style = MaterialTheme.typography.titleMedium)
                            if (city.region.isNotEmpty()) Muted(city.region)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingView() {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "alpha",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading weather" }
            .alpha(pulse),
    ) {
        Spacer(Modifier.height(32.dp))
        Bone(Modifier.size(width = 160.dp, height = 28.dp))
        Spacer(Modifier.height(16.dp))
        Bone(Modifier.size(width = 200.dp, height = 96.dp))
        Spacer(Modifier.height(32.dp))
        Bone(Modifier.fillMaxWidth().height(112.dp))
        Spacer(Modifier.height(16.dp))
        Bone(Modifier.fillMaxWidth().height(320.dp))
    }
}

@Composable
private fun Bone(modifier: Modifier) = Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x40FFFFFF)))

@Composable
private fun ErrorView(failure: Failure, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message(failure), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
private fun LoadedView(forecast: Forecast.Loaded, onRefresh: () -> Unit) {
    val weather = forecast.weather
    Column {
        forecast.refreshFailure?.let { OldForecastBar(it, weather.observedAt, onRefresh) }
        Spacer(Modifier.height(20.dp))
        Now(weather, forecast.refreshing, onRefresh)
        Spacer(Modifier.height(24.dp))
        // Advice from an old forecast could be wrong, so it is hidden until an update works.
        FeelsLike(weather, showAdvice = forecast.refreshFailure == null)
        Spacer(Modifier.height(16.dp))
        Hours(weather.hours)
        Spacer(Modifier.height(16.dp))
        Days(weather.days)
        Muted("Weather data by Open-Meteo.com", Modifier.padding(vertical = 16.dp))
    }
}

@Composable
private fun OldForecastBar(failure: Failure, observedAt: String, onRetry: () -> Unit) {
    Row(
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFE3A3))
            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${message(failure)} Showing the forecast from ${format(observedAt, "d MMM, h:mm a")}.",
            Modifier.weight(1f),
            color = Color(0xFF231A00),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onRetry) { Text("Retry", color = Color(0xFF5A3E00), fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun Now(weather: Weather, refreshing: Boolean, onRefresh: () -> Unit) {
    val sky = Sky.of(weather.code)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(weather.city.name, style = MaterialTheme.typography.headlineMedium)
            if (weather.city.region.isNotEmpty()) Muted(weather.city.region)
        }
        Box(Modifier.size(width = 92.dp, height = 48.dp), contentAlignment = Alignment.Center) {
            if (refreshing) {
                CircularProgressIndicator(
                    Modifier.size(22.dp).semantics { contentDescription = "Refreshing" },
                    strokeWidth = 2.dp,
                )
            } else {
                TextButton(onClick = onRefresh) { Text("Refresh") }
            }
        }
    }
    Text(degrees(weather.temperature), fontSize = 104.sp, lineHeight = 112.sp, fontWeight = FontWeight.Light)
    Text(
        if (sky == Sky.CLEAR && weather.isDay) "Sunny" else sky.label,
        style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.height(4.dp))
    Muted("Humidity ${weather.humidity}%, wind ${weather.windKmh.roundToInt()} km/h")
}

@Composable
private fun FeelsLike(weather: Weather, showAdvice: Boolean) {
    PanelBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Feels like", style = MaterialTheme.typography.titleMedium)
                Muted(feelsLikeNote(weather))
            }
            Text(degrees(weather.feelsLike), style = MaterialTheme.typography.headlineLarge)
        }
        if (showAdvice) {
            Spacer(Modifier.height(12.dp))
            weatherAdvice(weather) { format(it, "h a") }.forEach {
                Text(it, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun Hours(hours: List<Hour>) {
    PanelBox {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            items(hours, key = { it.time }) { hour ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Muted(format(hour.time, "h a"))
                    Symbol(Sky.of(hour.code), Modifier.padding(vertical = 8.dp))
                    Text(degrees(hour.temperature), fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun Days(days: List<Day>) {
    if (days.isEmpty()) return
    val coldest = days.minOf { it.low }
    val hottest = days.maxOf { it.high }
    PanelBox {
        days.forEachIndexed { index, day ->
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (index == 0) "Today" else LocalDate.parse(day.date).format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)),
                    Modifier.width(54.dp),
                )
                Symbol(Sky.of(day.code), Modifier.width(30.dp))
                Muted(day.rainChance?.let { "$it%" } ?: "", Modifier.width(44.dp), TextAlign.End)
                Muted(degrees(day.low), Modifier.width(44.dp), TextAlign.End)
                RangeBar(day, coldest, hottest, Modifier.weight(1f).padding(horizontal = 10.dp))
                Text(degrees(day.high), Modifier.width(38.dp), textAlign = TextAlign.End)
            }
        }
    }
}

/** Where this day's low and high sit inside the whole week. */
@Composable
private fun RangeBar(day: Day, coldest: Double, hottest: Double, modifier: Modifier) {
    val span = (hottest - coldest).coerceAtLeast(1.0)
    Canvas(modifier.height(6.dp)) {
        fun x(value: Double) = ((value - coldest) / span).toFloat() * size.width
        val y = size.height / 2
        drawLine(Color(0x40FFFFFF), Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
        drawLine(Sun, Offset(x(day.low), y), Offset(x(day.high), y), size.height, StrokeCap.Round)
    }
}

@Composable
private fun PanelBox(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(Panel)
        .padding(16.dp),
    content = content,
)

@Composable
private fun Symbol(sky: Sky, modifier: Modifier = Modifier) = Text(
    sky.symbol,
    modifier.clearAndSetSemantics { contentDescription = sky.label },
    fontSize = 20.sp,
)

@Composable
private fun Muted(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) = Text(
    text,
    modifier,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyMedium,
    textAlign = align,
)

private fun degrees(value: Double) = "${value.roundToInt()}°"

private fun format(time: String, pattern: String) =
    LocalDateTime.parse(time).format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))

private fun message(failure: Failure) = when (failure) {
    Failure.OFFLINE -> "No internet connection."
    Failure.TIMEOUT -> "The connection is too slow."
    Failure.SERVER -> "The weather service is not responding."
    Failure.BAD_DATA -> "The weather service sent an unreadable answer."
}
