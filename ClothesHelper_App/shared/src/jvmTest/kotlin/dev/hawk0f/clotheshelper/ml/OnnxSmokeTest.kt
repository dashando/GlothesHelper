package dev.hawk0f.clotheshelper.ml

import dev.hawk0f.clotheshelper.platform.JavaModelRunner
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class OnnxSmokeTest {
    @Test
    fun bundledModelsRunUsingJvmRuntime() = runBlocking {
        val runner = JavaModelRunner()
        val mask = runner.run("u2netp.onnx", FloatArray(3 * 320 * 320) { 0.2f }, longArrayOf(1, 3, 320, 320))
        val vector = runner.run("mobileclip2_s0.onnx", FloatArray(3 * 256 * 256) { 0.5f }, longArrayOf(1, 3, 256, 256))
        assertEquals(320 * 320, mask.size)
        assertEquals(512, vector.size)
        assertTrue(mask.all { it.isFinite() && it in 0f..1f })
        assertTrue(vector.all { it.isFinite() })
    }
}
