package com.srajan.weather.data

import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

/** Why a request failed. Each reason gets its own message on screen. */
enum class Failure { OFFLINE, TIMEOUT, SERVER, BAD_DATA }

class WeatherException(val failure: Failure, cause: Throwable) : Exception(cause)

interface WeatherRepository {
    /** The last forecast that loaded, or null on first launch. */
    suspend fun saved(): Weather?

    /** Fetches a fresh forecast and saves it. Throws [WeatherException]. */
    suspend fun fetch(city: City): Weather

    /** Throws [WeatherException]. An empty list means no match. */
    suspend fun search(name: String): List<City>
}

class OpenMeteoRepository(
    private val cacheFile: File,
    forecastUrl: String = "https://api.open-meteo.com/",
    geocodingUrl: String = "https://geocoding-api.open-meteo.com/",
    timeoutMillis: Long = 10_000,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : WeatherRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder().callTimeout(timeoutMillis, TimeUnit.MILLISECONDS).build()
    private val forecasts = retrofit(forecastUrl).create<ForecastApi>()
    private val geocoding = retrofit(geocodingUrl).create<GeocodingApi>()

    private fun retrofit(url: String) = Retrofit.Builder()
        .baseUrl(url)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    override suspend fun saved(): Weather? = withContext(io) {
        // A missing or damaged file only means there is nothing to show yet.
        runCatching { json.decodeFromString<Weather>(cacheFile.readText()) }.getOrNull()
    }

    override suspend fun fetch(city: City): Weather {
        val weather = request { forecasts.forecast(city.latitude, city.longitude).toWeather(city) }
        withContext(io) { runCatching { cacheFile.writeText(json.encodeToString(weather)) } }
        return weather
    }

    override suspend fun search(name: String): List<City> =
        request { geocoding.search(name).results.map { it.toCity() } }

    private suspend fun <T> request(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e // A cancelled request is not a failure.
    } catch (e: HttpException) {
        throw WeatherException(Failure.SERVER, e)
    } catch (e: SocketTimeoutException) {
        throw WeatherException(Failure.TIMEOUT, e)
    } catch (e: IOException) {
        // OkHttp reports its call timeout as an InterruptedIOException with this message.
        throw WeatherException(if (e.message == "timeout") Failure.TIMEOUT else Failure.OFFLINE, e)
    } catch (e: Exception) {
        // Wrong JSON, or lists of different lengths.
        throw WeatherException(Failure.BAD_DATA, e)
    }
}
