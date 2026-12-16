package dev.hawk0f.clotheshelper.platform

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.room.Room
import dev.hawk0f.clotheshelper.data.*
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.ml.OfflineRecognizer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.*
import kotlinx.coroutines.swing.Swing
import org.jetbrains.skia.Image
import java.io.File
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

class DesktopServices : PlatformServices {
    private val directory = File(when {
        System.getProperty("os.name").startsWith("Mac") -> "${System.getProperty("user.home")}/Library/Application Support/WARDROBE-AI"
        System.getProperty("os.name").startsWith("Windows") -> "${System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home")}/WARDROBE-AI"
        else -> "${System.getenv("XDG_DATA_HOME") ?: "${System.getProperty("user.home")}/.local/share"}/WARDROBE-AI"
    }).apply { mkdirs() }
    private val database = configureDatabase(Room.databaseBuilder<WardrobeDatabase>(File(directory, "wardrobe.db").absolutePath))
    override val wardrobe = RoomWardrobeRepository(database)
    override val cities = RoomCityStorage(database)
    override val photos = FilePhotoStorage(File(directory, "photos"))
    override val recognizer = OfflineRecognizer(JavaModelRunner())
    private val httpClient = configuredClient(HttpClient(OkHttp))
    override val weather = OpenMeteoRepository(httpClient)
    override val trends = RemoteTrendsRepository(httpClient)
    override val platformName = "Desktop"
}

@Composable
actual fun rememberPhotoPicker(onResult: (ImportedPhoto?) -> Unit, onError: (String) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latestResult by rememberUpdatedState(onResult)
    val latestError by rememberUpdatedState(onError)
    return {
        scope.launch {
            try {
                val file = withContext(Dispatchers.Swing) {
                    val chooser = JFileChooser()
                    chooser.fileFilter = FileNameExtensionFilter("Фотографии JPEG и PNG", "jpg", "jpeg", "png")
                    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
                }
                val photo = withContext(Dispatchers.IO) {
                    file?.let {
                        require(it.length() <= 25 * 1024 * 1024) { "Фотография должна быть меньше 25 МБ" }
                        ImportedPhoto(it.readBytes(), it.name)
                    }
                }
                latestResult(photo)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                latestError(error.message ?: "Не удалось открыть фотографию")
            }
        }
    }
}

actual fun decodePixels(bytes: ByteArray): PixelImage {
    val image = ImageIO.read(ByteArrayInputStream(bytes)) ?: error("Не удалось прочитать фото. Используйте JPEG или PNG")
    require(image.width.toLong() * image.height <= 40_000_000) { "Слишком большое изображение" }
    return PixelImage(image.width, image.height, image.getRGB(0, 0, image.width, image.height, null, 0, image.width))
}
actual fun decodePreview(bytes: ByteArray): ImageBitmap = Image.makeFromEncoded(bytes).toComposeImageBitmap()
