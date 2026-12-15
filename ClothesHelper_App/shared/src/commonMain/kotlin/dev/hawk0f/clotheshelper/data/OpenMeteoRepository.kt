package dev.hawk0f.clotheshelper.data

import dev.hawk0f.clotheshelper.domain.*
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.datetime.*
import kotlinx.serialization.Serializable
import kotlin.time.Instant

class OpenMeteoRepository(private val client: HttpClient) : WeatherRepository {
    override suspend fun searchCities(query: String): List<City> {
        require(query.trim().length >= 2) { "Введите минимум две буквы города" }
        val response = client.get("https://geocoding-api.open-meteo.com/v1/search") {
            url {
                parameters.append("name", query.trim())
                parameters.append("count", "8")
                parameters.append("language", "ru")
                parameters.append("format", "json")
            }
        }.body<GeocodingResponse>()
        return response.results.map { City(it.id, it.name, it.country, it.admin1, it.latitude, it.longitude, it.timezone) }
    }

    override suspend fun forecast(city: City, date: String, hour: Int): WeatherConditions {
        require(hour in 0..23)
        val target = LocalDate.parse(date).atTime(hour, 0).toInstant(TimeZone.of(city.timezone)).epochSeconds
        val response = client.get("https://api.open-meteo.com/v1/forecast") {
            url {
                parameters.append("latitude", city.latitude.toString())
                parameters.append("longitude", city.longitude.toString())
                parameters.append("hourly", "apparent_temperature,precipitation_probability,wind_speed_10m")
                parameters.append("wind_speed_unit", "ms")
                parameters.append("timeformat", "unixtime")
                parameters.append("timezone", city.timezone)
                parameters.append("start_date", date)
                parameters.append("end_date", date)
            }
        }.body<ForecastResponse>()
        val hourly = response.hourly
        val index = hourly.time.indexOfFirst { it == target }
        check(index >= 0) { "На выбранный час прогноз недоступен" }
        val temperature = hourly.apparent_temperature.getOrNull(index)
        val rain = hourly.precipitation_probability.getOrNull(index)
        val wind = hourly.wind_speed_10m.getOrNull(index)
        check(temperature != null && rain != null && wind != null) { "Сервис вернул неполный прогноз" }
        return WeatherConditions(temperature, rain, wind, target)
    }
}

@Serializable
private data class GeocodingResponse(val results: List<CityDto> = emptyList())
@Serializable
private data class CityDto(val id: Int, val name: String, val latitude: Double, val longitude: Double, val timezone: String, val country: String = "", val admin1: String = "")
@Serializable
private data class ForecastResponse(val hourly: HourlyDto)
@Serializable
private data class HourlyDto(val time: List<Long>, val apparent_temperature: List<Double?>, val precipitation_probability: List<Int?>, val wind_speed_10m: List<Double?>)
