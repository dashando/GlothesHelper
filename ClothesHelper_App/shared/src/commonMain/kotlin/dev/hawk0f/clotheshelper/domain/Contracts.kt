package dev.hawk0f.clotheshelper.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

interface WardrobeRepository {
    val items: Flow<List<ClothingItem>>
    suspend fun save(item: ClothingItem)
    suspend fun delete(id: String)
}

interface PhotoStorage {
    suspend fun import(photo: ImportedPhoto): String
    suspend fun read(id: String): ByteArray
    suspend fun delete(id: String)
}

interface ClothingRecognizer {
    suspend fun recognize(
        photo: ImportedPhoto,
        mode: RecognitionMode = RecognitionMode.AUTO,
        progress: (String) -> Unit
    ): Recognition
}

interface WeatherRepository {
    suspend fun searchCities(query: String): List<City>
    suspend fun forecast(city: City, date: String, hour: Int): WeatherConditions
}

interface OutfitRecommender {
    fun recommend(items: List<ClothingItem>, weather: WeatherConditions, occasion: Occasion): RecommendationResult
}

interface ModelRunner {
    suspend fun run(model: String, input: FloatArray, shape: LongArray): FloatArray
}

interface CityStorage {
    suspend fun load(): City?
    suspend fun save(city: City)
}

interface TrendsRepository {
    suspend fun fetchTrends(season: Season, now: Instant, timezone: TimeZone): SeasonTrendsReport
}
