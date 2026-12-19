package com.srajan.weather

import com.srajan.weather.data.City
import com.srajan.weather.data.Failure
import com.srajan.weather.data.OpenMeteoRepository
import com.srajan.weather.data.Sky
import com.srajan.weather.data.WeatherException
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OpenMeteoRepositoryTest {

    @get:Rule val folder = TemporaryFolder()
    private val server = MockWebServer()
    private val city = City("Indore", "Madhya Pradesh, India", 22.7, 75.8)
    private lateinit var repository: OpenMeteoRepository

    @Before fun setUp() {
        server.start()
        val url = server.url("/").toString()
        repository = OpenMeteoRepository(folder.root.resolve("cache.json"), url, url, timeoutMillis = 500)
    }

    @After fun tearDown() = server.shutdown()

    @Test fun `reads a forecast and saves it for offline use`() = runBlocking {
        assertNull(repository.saved())
        server.enqueue(MockResponse().setBody(FORECAST))
        val weather = repository.fetch(city)
        assertEquals(18.6, weather.temperature, 0.0)
        assertEquals(false, weather.isDay)
        assertEquals(2, weather.hours.size)
        assertNull(weather.days[1].rainChance)
        assertEquals(weather, repository.saved())
    }

    @Test fun `a damaged cache file is ignored`() = runBlocking {
        folder.root.resolve("cache.json").writeText("{oops")
        assertNull(repository.saved())
    }

    @Test fun `search without a match is an empty list`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"generationtime_ms":0.5}"""))
        assertEquals(emptyList<City>(), repository.search("zzzz"))
    }

    @Test fun `each kind of failure is told apart`() {
        assertFails(Failure.SERVER, MockResponse().setResponseCode(500))
        assertFails(Failure.BAD_DATA, MockResponse().setBody("""{"current":{}}"""))
        assertFails(Failure.TIMEOUT, MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        assertFails(Failure.OFFLINE, MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
    }

    @Test fun `weather codes map to a sky`() {
        assertEquals(Sky.CLEAR, Sky.of(0))
        assertEquals(Sky.RAIN, Sky.of(61))
        assertEquals(Sky.SNOW, Sky.of(75))
        assertEquals(Sky.STORM, Sky.of(95))
        assertEquals(Sky.UNKNOWN, Sky.of(42))
    }

    private fun assertFails(expected: Failure, response: MockResponse) = runBlocking {
        server.enqueue(response)
        try {
            repository.fetch(city)
            fail("expected $expected")
        } catch (e: WeatherException) {
            assertEquals(expected, e.failure)
        }
    }

    private companion object {
        const val FORECAST = """{
            "latitude":22.75,"elevation":553.0,
            "current":{"time":"2026-12-19T22:30","interval":900,"temperature_2m":18.6,"apparent_temperature":17.2,
                "relative_humidity_2m":55,"wind_speed_10m":7.1,"weather_code":0,"is_day":0},
            "hourly":{"time":["2026-12-19T22:00","2026-12-19T23:00"],"temperature_2m":[18.9,18.1],"weather_code":[0,1]},
            "daily":{"time":["2026-12-19","2026-12-20"],"weather_code":[0,3],"temperature_2m_max":[27.1,26.4],
                "temperature_2m_min":[12.0,11.5],"precipitation_probability_max":[0,null]}
        }"""
    }
}
