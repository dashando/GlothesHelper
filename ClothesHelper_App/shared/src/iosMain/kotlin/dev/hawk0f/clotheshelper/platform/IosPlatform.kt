@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package dev.hawk0f.clotheshelper.platform

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.ComposeUIViewController
import androidx.room.Room
import dev.hawk0f.clotheshelper.data.*
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.ml.OfflineRecognizer
import dev.hawk0f.clotheshelper.ui.App
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.*
import kotlinx.coroutines.*
import org.jetbrains.skia.*
import platform.Foundation.*
import platform.UIKit.*
import platform.PhotosUI.*
import platform.darwin.NSObject
import platform.posix.memcpy

private var photoPresenter: UIViewController? = null

fun MainViewController(): UIViewController {
    val services = IosServices()
    return ComposeUIViewController { App(services) }.also { photoPresenter = it }
}

actual fun newId(): String = NSUUID().UUIDString.lowercase()

class IosServices : PlatformServices {
    private val directory = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
    init {
        NSFileManager.defaultManager.createDirectoryAtPath(directory, true, null, null)
    }
    private val database = configureDatabase(Room.databaseBuilder<WardrobeDatabase>("$directory/wardrobe.db"))
    override val wardrobe = RoomWardrobeRepository(database)
    override val cities = RoomCityStorage(database)
    override val photos = IosPhotoStorage("$directory/photos")
    override val recognizer = OfflineRecognizer(IosModelRunner())
    private val httpClient = configuredClient(HttpClient(Darwin))
    override val weather = OpenMeteoRepository(httpClient)
    override val trends = RemoteTrendsRepository(httpClient)
    override val platformName = "iOS"
}

fun NSData.toBytes(): ByteArray = ByteArray(length.toInt()).also { result ->
    if (result.isNotEmpty()) result.usePinned { memcpy(it.addressOf(0), bytes, length) }
}
fun ByteArray.toData(): NSData = if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

class IosPhotoStorage(private val directory: String) : PhotoStorage {
    init {
        check(NSFileManager.defaultManager.createDirectoryAtPath(directory, true, null, null)) { "Не удалось создать хранилище фото" }
    }
    override suspend fun import(photo: ImportedPhoto): String = withContext(Dispatchers.Default) {
        require(photo.bytes.size <= 25 * 1024 * 1024) { "Фотография должна быть меньше 25 МБ" }
        decodePixels(photo.bytes)
        val id = newId()
        check(photo.bytes.toData().writeToFile(path(id), true)) { "Не удалось сохранить фотографию" }
        id
    }
    override suspend fun read(id: String): ByteArray = withContext(Dispatchers.Default) {
        NSData.dataWithContentsOfFile(path(id))?.toBytes() ?: error("Фотография недоступна")
    }
    override suspend fun delete(id: String) {
        val path = path(id)
        if (NSFileManager.defaultManager.fileExistsAtPath(path)) check(NSFileManager.defaultManager.removeItemAtPath(path, null)) { "Не удалось удалить фото" }
    }
    private fun path(id: String): String {
        require(id.matches(Regex("[a-f0-9-]{36}")))
        return "$directory/$id"
    }
}

private class PhotoDelegate(private val onResult: (ImportedPhoto?) -> Unit, private val onError: (String) -> Unit) : NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult
        if (result == null) {
            onResult(null)
            return
        }
        result.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { data, error ->
            if (data == null) onError(error?.localizedDescription ?: "Не удалось открыть фото")
            else try {
                require(data.length <= 25uL * 1024uL * 1024uL) { "Фотография должна быть меньше 25 МБ" }
                val image = UIImage.imageWithData(data) ?: error("Не удалось прочитать фото")
                val dimensions = image.size.useContents { width to height }
                require(dimensions.first > 0 && dimensions.second > 0 && dimensions.first * dimensions.second <= 40_000_000) { "Слишком большое изображение" }
                val resize = minOf(1.0, 2048 / maxOf(dimensions.first, dimensions.second))
                val width = dimensions.first * resize
                val height = dimensions.second * resize
                val format = UIGraphicsImageRendererFormat().apply {
                    scale = 1.0
                    opaque = true
                }
                val normalized = UIGraphicsImageRenderer(size = platform.CoreGraphics.CGSizeMake(width, height), format = format).imageWithActions {
                    image.drawInRect(platform.CoreGraphics.CGRectMake(0.0, 0.0, width, height))
                }
                val bytes = UIImageJPEGRepresentation(normalized, 0.9)?.toBytes() ?: error("Не удалось подготовить фото")
                onResult(ImportedPhoto(bytes, "Вещь.jpg"))
            } catch (failure: Exception) {
                onError(failure.message ?: "Не удалось открыть фото")
            }
        }
    }
}

@Composable
actual fun rememberPhotoPicker(onResult: (ImportedPhoto?) -> Unit, onError: (String) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latestResult by rememberUpdatedState(onResult)
    val latestError by rememberUpdatedState(onError)
    val delegate = remember {
        PhotoDelegate({ photo -> scope.launch { latestResult(photo) } }, { error -> scope.launch { latestError(error) } })
    }
    return {
        val configuration = PHPickerConfiguration()
        configuration.selectionLimit = 1
        configuration.filter = PHPickerFilter.imagesFilter
        val picker = PHPickerViewController(configuration)
        picker.delegate = delegate
        photoPresenter?.presentViewController(picker, true, null)
    }
}

actual fun decodePixels(bytes: ByteArray): PixelImage {
    val image = Image.makeFromEncoded(bytes)
    require(image.width.toLong() * image.height <= 40_000_000) { "Слишком большое изображение" }
    val bitmap = Bitmap()
    check(bitmap.allocPixels(ImageInfo(image.width, image.height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)))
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
