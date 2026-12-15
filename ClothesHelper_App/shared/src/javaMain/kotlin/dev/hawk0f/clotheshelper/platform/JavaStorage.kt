package dev.hawk0f.clotheshelper.platform

import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.resources.Res
import ai.onnxruntime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

actual fun newId(): String = UUID.randomUUID().toString()

class FilePhotoStorage(private val directory: File) : PhotoStorage {
    init {
        check(directory.exists() || directory.mkdirs()) { "Не удалось создать хранилище фотографий" }
    }
    override suspend fun import(photo: ImportedPhoto): String = withContext(Dispatchers.IO) {
        require(photo.bytes.size <= 25 * 1024 * 1024) { "Фотография должна быть меньше 25 МБ" }
        decodePixels(photo.bytes)
        val id = newId()
        val pending = File(directory, "$id.tmp")
        try {
            pending.writeBytes(photo.bytes)
            Files.move(pending.toPath(), resolve(id).toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            pending.delete()
        }
        id
    }
    override suspend fun read(id: String) = withContext(Dispatchers.IO) { resolve(id).readBytes() }
    override suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val file = resolve(id)
        check(!file.exists() || file.delete()) { "Не удалось удалить фотографию" }
    }
    private fun resolve(id: String): File {
        require(id.matches(Regex("[a-f0-9-]{36}")))
        return File(directory, id)
    }
}

class JavaModelRunner : ModelRunner {
    private val environment = OrtEnvironment.getEnvironment()
    private val sessions = mutableMapOf<String, OrtSession>()
    private val mutex = Mutex()
    override suspend fun run(model: String, input: FloatArray, shape: LongArray): FloatArray = mutex.withLock {
        val session = sessions[model] ?: withContext(Dispatchers.IO) {
            val bytes = Res.readBytes("files/models/$model")
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(2)
                options.setInterOpNumThreads(1)
                environment.createSession(bytes, options)
            }
        }.also { sessions[model] = it }
        withContext(Dispatchers.Default) {
            OnnxTensor.createTensor(environment, FloatBuffer.wrap(input), shape).use { tensor ->
                session.run(mapOf(session.inputNames.first() to tensor)).use { result ->
                    val output = result[0] as OnnxTensor
                    val buffer = output.floatBuffer
                    FloatArray(buffer.remaining()).also { buffer.get(it) }
                }
            }
        }
    }
}
