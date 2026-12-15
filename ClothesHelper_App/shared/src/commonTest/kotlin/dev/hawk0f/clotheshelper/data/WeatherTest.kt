package dev.hawk0f.clotheshelper.data

import dev.hawk0f.clotheshelper.domain.City
import dev.hawk0f.clotheshelper.platform.configuredClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.*
import kotlin.test.*

class WeatherTest {
    private val city = City(1, "New York", "US", "NY", 40.7, -74.0, "America/New_York")

    @Test
    fun selectsHourInCityTimezoneAcrossDaylightSavingTransition() = runTest {
        val target = LocalDate(2026, 11, 1).atTime(12, 0).toInstant(TimeZone.of(city.timezone)).epochSeconds
        val client = configuredClient(HttpClient(MockEngine { request ->
            assertEquals("America/New_York", request.url.parameters["timezone"])
            assertEquals("2026-11-01", request.url.parameters["start_date"])
            assertEquals("ms", request.url.parameters["wind_speed_unit"])
            respond("""{"hourly":{"time":[${target - 3600},$target],"apparent_temperature":[6.0,9.0],"precipitation_probability":[10,70],"wind_speed_10m":[2.0,4.5]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }))
        try {
            val weather = OpenMeteoRepository(client).forecast(city, "2026-11-01", 12)
            assertEquals(9.0, weather.apparentTemperature)
            assertEquals(70, weather.precipitationProbability)
            assertEquals(target, weather.timestamp)
        } finally {
            client.close()
        }
    }

    @Test
    fun rejectsMissingHourlyConditions() = runTest {
        val target = LocalDate(2026, 10, 3).atTime(12, 0).toInstant(TimeZone.of(city.timezone)).epochSeconds
        val client = configuredClient(HttpClient(MockEngine {
            respond("""{"hourly":{"time":[$target],"apparent_temperature":[null],"precipitation_probability":[10],"wind_speed_10m":[2.0]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }))
        try {
            assertFailsWith<IllegalStateException> { OpenMeteoRepository(client).forecast(city, "2026-10-03", 12) }
        } finally {
            client.close()
        }
    }
}
