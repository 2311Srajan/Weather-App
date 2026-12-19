package com.srajan.weather.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.srajan.weather.data.Sky

val Sun = Color(0xFFFFC94D)
val Panel = Color(0x33061826)

@Composable
fun WeatherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Sun,
            onPrimary = Color(0xFF231A00),
            background = Color(0xFF123A5A),
            surface = Color(0xFF123A5A),
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color(0xFFD5E3EE),
        ),
    ) {
        // There is no Surface behind the screen, so set the default text color here.
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}

/** Background for the sky outside. Every pair is dark enough for white text. */
fun skyBrush(sky: Sky, isDay: Boolean): Brush = Brush.verticalGradient(
    when {
        !isDay -> listOf(Color(0xFF0B1730), Color(0xFF1E3358))
        sky == Sky.CLEAR -> listOf(Color(0xFF0F4C81), Color(0xFF2A6A9C))
        sky == Sky.STORM -> listOf(Color(0xFF231F3A), Color(0xFF443F63))
        else -> listOf(Color(0xFF2B4356), Color(0xFF4A6275))
    },
)
