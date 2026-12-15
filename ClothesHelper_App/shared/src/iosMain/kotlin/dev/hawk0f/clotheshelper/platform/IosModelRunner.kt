@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package dev.hawk0f.clotheshelper.platform

import cocoapods.onnxruntime_objc.*
import dev.hawk0f.clotheshelper.domain.ModelRunner
import dev.hawk0f.clotheshelper.resources.Res
import kotlinx.cinterop.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import platform.Foundation.*
import platform.posix.memcpy

class IosModelRunner : ModelRunner {
    private val environment = ORTEnv(ORTLoggingLevel.ORTLoggingLevelWarning, null)
    private val sessions = mutableMapOf<String, ORTSession>()
    private val mutex = Mutex()
    override suspend fun run(model: String, input: FloatArray, shape: LongArray): FloatArray = mutex.withLock {
        val session = sessions[model] ?: run {
            val directory = "${NSTemporaryDirectory()}clotheshelper-models"
            NSFileManager.defaultManager.createDirectoryAtPath(directory, true, null, null)
            val path = "$directory/$model"
            val bytes = Res.readBytes("files/models/$model")
            check(bytes.toData().writeToFile(path, true)) { "Не удалось подготовить модель" }
            val options = ORTSessionOptions(null)
            options.setIntraOpNumThreads(2, null)
            ORTSession(environment, path, options, null).also { sessions[model] = it }
        }
        withContext(Dispatchers.Default) {
            val data = NSMutableData.dataWithLength((input.size * 4).toULong())!!
            input.usePinned { memcpy(data.mutableBytes, it.addressOf(0), (input.size * 4).toULong()) }
            val tensor = ORTValue(data, ORTTensorElementDataType.ORTTensorElementDataTypeFloat, shape.map { NSNumber(longLong = it) }, null)
            val output = session.runWithInputs(mapOf("image" to tensor), setOf("output"), null, null)?.get("output") as? ORTValue ?: error("Локальная модель не вернула результат")
            val outputData = output.tensorDataWithError(null) ?: error("Не удалось прочитать результат модели")
            FloatArray((outputData.length / 4uL).toInt()).also { result ->
                result.usePinned { memcpy(it.addressOf(0), outputData.bytes, outputData.length) }
            }
        }
    }
}
