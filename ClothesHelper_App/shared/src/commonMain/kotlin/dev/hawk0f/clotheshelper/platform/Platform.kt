package dev.hawk0f.clotheshelper.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import dev.hawk0f.clotheshelper.domain.*
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

interface PlatformServices {
    val wardrobe: WardrobeRepository
    val cities: CityStorage
    val photos: PhotoStorage
    val recognizer: ClothingRecognizer
    val weather: WeatherRepository
    val trends: TrendsRepository
    val platformName: String
}

@Composable
expect fun rememberPhotoPicker(onResult: (ImportedPhoto?) -> Unit, onError: (String) -> Unit): () -> Unit
expect fun decodePixels(bytes: ByteArray): PixelImage
expect fun decodePreview(bytes: ByteArray): ImageBitmap
expect fun newId(): String

fun configuredClient(client: HttpClient) = client.config {
    expectSuccess = true
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 15000
        connectTimeoutMillis = 15000
    }
}
