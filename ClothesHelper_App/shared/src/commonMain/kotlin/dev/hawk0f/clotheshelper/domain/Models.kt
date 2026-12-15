package dev.hawk0f.clotheshelper.domain

import kotlinx.serialization.Serializable

@Serializable
enum class Category(val title: String) {
    TOP("Верх"), BOTTOM("Брюки / юбка"), DRESS("Платье"), OUTERWEAR("Верхняя одежда"), SHOES("Обувь"), ACCESSORY("Аксессуар")
}

@Serializable
enum class GarmentColor(val title: String, val rgb: Int) {
    BLACK("Чёрный", 0x242424), WHITE("Белый", 0xF4F2ED), GRAY("Серый", 0x969696),
    BEIGE("Бежевый", 0xD3BD98), BROWN("Коричневый", 0x79543C), BLUE("Синий", 0x39648D),
    GREEN("Зелёный", 0x4B7855), RED("Красный", 0xAD4244), YELLOW("Жёлтый", 0xD6AF3D),
    PURPLE("Фиолетовый", 0x77568C), PINK("Розовый", 0xD188A7)
}

@Serializable
enum class Warmth(val title: String, val minimum: Double, val maximum: Double) {
    LIGHT("Лёгкая", 18.0, 50.0), MILD("Демисезонная", 8.0, 28.0),
    WARM("Тёплая", -5.0, 18.0), INSULATED("Зимняя", -40.0, 8.0)
}

@Serializable
enum class Style(val title: String) {
    CASUAL("Повседневный"), SMART("Деловой"), SPORT("Спортивный")
}

@Serializable
enum class Occasion(val title: String) {
    STUDY("Учёба"), WORK("Работа"), DATE("Свидание"), WALK("Прогулка"), GYM("Спортзал")
}

@Serializable
enum class RecognitionMode(val title: String) {
    AUTO("Авто"),
    STANDALONE("Отдельная вещь"),
    ON_PERSON("На человеке")
}

@Serializable
data class ClothingItem(
    val id: String,
    val name: String,
    val category: Category,
    val color: GarmentColor,
    val warmth: Warmth,
    val style: Style,
    val rainSuitable: Boolean = false,
    val photoId: String? = null
)

@Serializable
data class City(
    val id: Int,
    val name: String,
    val country: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String
) {
    val title: String get() = listOf(name, region, country).filter { it.isNotBlank() }.joinToString(", ")
}

@Serializable
data class WeatherConditions(
    val apparentTemperature: Double,
    val precipitationProbability: Int,
    val windSpeed: Double,
    val timestamp: Long,
    val manual: Boolean = false
) {
    val rainy: Boolean get() = precipitationProbability >= 50
}

data class Outfit(val items: List<ClothingItem>, val reasons: List<String>, val score: Int)
data class RecommendationResult(val outfits: List<Outfit>, val missing: Set<Category>)
data class DetectedGarment(
    val category: Category,
    val color: GarmentColor,
    val categoryScore: Float,
    val zoneLabel: String
)
data class Recognition(
    val category: Category,
    val color: GarmentColor,
    val categoryScore: Float,
    val isPersonPhoto: Boolean = false,
    val detectedItems: List<DetectedGarment> = emptyList()
)
data class ImportedPhoto(val bytes: ByteArray, val name: String)
data class PixelImage(val width: Int, val height: Int, val argb: IntArray)
