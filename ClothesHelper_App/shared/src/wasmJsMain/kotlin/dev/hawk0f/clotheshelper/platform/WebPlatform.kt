package dev.hawk0f.clotheshelper.platform

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import dev.hawk0f.clotheshelper.data.OpenMeteoRepository
import dev.hawk0f.clotheshelper.data.RemoteTrendsRepository
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.ml.OfflineRecognizer
import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import org.jetbrains.skia.*
import kotlin.js.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@JsFun("() => crypto.randomUUID()")
private external fun randomId(): String
actual fun newId(): String = randomId()

@JsFun("(operation, payload, ok, fail) => window.clothesHelper.invoke(operation, payload).then(ok).catch(e => fail(String(e.message || e)))")
private external fun invokeBridge(operation: String, payload: String, ok: (String) -> Unit, fail: (String) -> Unit)

suspend fun bridge(operation: String, payload: String = ""): String = suspendCancellableCoroutine { continuation ->
    invokeBridge(operation, payload, { if (continuation.isActive) continuation.resume(it) }, { if (continuation.isActive) continuation.resumeWithException(IllegalStateException(it)) })
}

@JsFun("(value) => window.clothesHelper.decodeBase64(value)")
private external fun decodeBase64(value: String): JsArray<JsNumber>
@JsFun("(values) => window.clothesHelper.encodeBase64(values)")
private external fun encodeBase64(values: JsArray<JsNumber>): String

fun bytesToBase64(bytes: ByteArray): String = encodeBase64(bytes.map { (it.toInt() and 255).toJsNumber() }.toJsArray())
fun bytesFromBase64(value: String): ByteArray {
    val array = decodeBase64(value)
    return ByteArray(array.length) { array[it]!!.toInt().toByte() }
}

class IndexedDbWardrobe : WardrobeRepository {
    private val state = MutableStateFlow<List<ClothingItem>>(emptyList())
    private val mutex = Mutex()
    override val items: kotlinx.coroutines.flow.Flow<List<ClothingItem>> = kotlinx.coroutines.flow.flow {
        mutex.withLock { reload() }
        state.collect { emit(it) }
    }
    private suspend fun reload() {
        state.value = Json.decodeFromString(bridge("listItems"))
    }
    override suspend fun save(item: ClothingItem) = mutex.withLock {
        bridge("saveItem", Json.encodeToString(item))
        state.value = state.value.filterNot { it.id == item.id } + item
    }
    override suspend fun delete(id: String) = mutex.withLock {
        bridge("deleteItem", id)
        state.value = state.value.filterNot { it.id == id }
    }
}

class BrowserPhotoStorage : PhotoStorage {
    override suspend fun import(photo: ImportedPhoto): String {
        require(photo.bytes.size <= 25 * 1024 * 1024) { "Фотография должна быть меньше 25 МБ" }
        decodePixels(photo.bytes)
        return bridge("savePhoto", bytesToBase64(photo.bytes))
    }
    override suspend fun read(id: String) = bytesFromBase64(bridge("readPhoto", id))
    override suspend fun delete(id: String) {
        bridge("deletePhoto", id)
    }
}

class BrowserModelRunner : ModelRunner {
    override suspend fun run(model: String, input: FloatArray, shape: LongArray): FloatArray {
        val payload = Json.encodeToString(ModelInput(model, input.toList(), shape.toList()))
        try {
            return Json.decodeFromString<List<Float>>(bridge("runModel", payload)).toFloatArray()
        } catch (error: CancellationException) {
            withContext(NonCancellable) { bridge("cancelModels") }
            throw error
        }
    }
}

@kotlinx.serialization.Serializable
private data class ModelInput(val model: String, val input: List<Float>, val shape: List<Long>)

class BrowserCityStorage : CityStorage {
    override suspend fun load(): City? = bridge("loadCity").takeIf { it.isNotEmpty() }?.let { Json.decodeFromString<City>(it) }
    override suspend fun save(city: City) {
        bridge("saveCity", Json.encodeToString(city))
    }
}

class WebServices : PlatformServices {
    override val wardrobe = IndexedDbWardrobe()
    override val cities = BrowserCityStorage()
    override val photos = BrowserPhotoStorage()
    override val recognizer = OfflineRecognizer(BrowserModelRunner())
    private val httpClient = configuredClient(HttpClient(Js))
    override val weather = OpenMeteoRepository(httpClient)
    override val trends = RemoteTrendsRepository(httpClient)
    override val platformName = "Web · данные в этом браузере"
}

@Composable
actual fun rememberPhotoPicker(onResult: (ImportedPhoto?) -> Unit, onError: (String) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latestResult by rememberUpdatedState(onResult)
    val latestError by rememberUpdatedState(onError)
    return {
        scope.launch {
            try {
                val result = bridge("pickPhoto")
                latestResult(if (result.isEmpty()) null else ImportedPhoto(bytesFromBase64(result), "Вещь.jpg"))
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                latestError(error.message ?: "Не удалось открыть фото")
            }
        }
    }
}

actual fun decodePixels(bytes: ByteArray): PixelImage {
    val image = Image.makeFromEncoded(bytes)
    require(image.width.toLong() * image.height <= 40_000_000) { "Слишком большое изображение" }
    val info = ImageInfo(image.width, image.height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
    val bitmap = Bitmap()
    check(bitmap.allocPixels(info))
    check(image.readPixels(bitmap))
    val pixels = bitmap.readPixels() ?: error("Не удалось прочитать фото")
    val result = PixelImage(image.width, image.height, IntArray(image.width * image.height) { i ->
        val p = i * 4
        ((pixels[p + 3].toInt() and 255) shl 24) or ((pixels[p].toInt() and 255) shl 16) or ((pixels[p + 1].toInt() and 255) shl 8) or (pixels[p + 2].toInt() and 255)
    })
    bitmap.close()
    image.close()
    return result
}
actual fun decodePreview(bytes: ByteArray): ImageBitmap = Image.makeFromEncoded(bytes).toComposeImageBitmap()
