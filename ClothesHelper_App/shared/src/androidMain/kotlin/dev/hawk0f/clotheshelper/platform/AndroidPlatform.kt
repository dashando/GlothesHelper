package dev.hawk0f.clotheshelper.platform

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.room.Room
import dev.hawk0f.clotheshelper.data.*
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.ml.OfflineRecognizer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.*
import java.io.File
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class AndroidServices(context: Context) : PlatformServices {
    private val database = configureDatabase(Room.databaseBuilder<WardrobeDatabase>(context, context.getDatabasePath("wardrobe.db").absolutePath))
    override val wardrobe = RoomWardrobeRepository(database)
    override val cities = RoomCityStorage(database)
    override val photos = FilePhotoStorage(File(context.filesDir, "photos"))
    override val recognizer = OfflineRecognizer(JavaModelRunner())
    private val httpClient = configuredClient(HttpClient(OkHttp))
    override val weather = OpenMeteoRepository(httpClient)
    override val trends = RemoteTrendsRepository(httpClient)
    override val platformName = "Android"
}

@Composable
actual fun rememberPhotoPicker(onResult: (ImportedPhoto?) -> Unit, onError: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestResult by rememberUpdatedState(onResult)
    val latestError by rememberUpdatedState(onError)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) latestResult(null)
        else scope.launch {
            try {
                val photo = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytesLimited(25 * 1024 * 1024)
                    } ?: error("Нет доступа к выбранной фотографии")
                    val normalized = orientedBitmap(bytes)
                    val output = ByteArrayOutputStream()
                    normalized.compress(Bitmap.CompressFormat.JPEG, 90, output)
                    normalized.recycle()
                    ImportedPhoto(output.toByteArray(), "Вещь.jpg")
                }
                latestResult(photo)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                latestError(error.message ?: "Не удалось открыть фотографию")
            }
        }
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

private fun java.io.InputStream.readBytesLimited(limit: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        require(output.size() + count <= limit) { "Фотография должна быть меньше 25 МБ" }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private fun orientedBitmap(bytes: ByteArray): Bitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    require(options.outWidth > 0 && options.outHeight > 0) { "Некорректное изображение" }
    require(options.outWidth.toLong() * options.outHeight <= 40_000_000) { "Слишком большое изображение" }
    options.inJustDecodeBounds = false
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2048) options.inSampleSize *= 2
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: error("Не удалось прочитать фото")
    val orientation = runCatching { ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)
    val matrix = Matrix()
    when (orientation) {
        2 -> matrix.setScale(-1f, 1f)
        3 -> matrix.setRotate(180f)
        4 -> matrix.setScale(1f, -1f)
        5 -> { matrix.setRotate(90f)
            matrix.postScale(-1f, 1f) }
        6 -> matrix.setRotate(90f)
        7 -> { matrix.setRotate(270f)
            matrix.postScale(-1f, 1f) }
        8 -> matrix.setRotate(270f)
    }
    val normalized = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (normalized !== bitmap) bitmap.recycle()
    return normalized
}

actual fun decodePixels(bytes: ByteArray): PixelImage {
    val bitmap = orientedBitmap(bytes)
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val image = PixelImage(bitmap.width, bitmap.height, pixels)
    bitmap.recycle()
    return image
}
actual fun decodePreview(bytes: ByteArray): ImageBitmap = orientedBitmap(bytes).asImageBitmap()
