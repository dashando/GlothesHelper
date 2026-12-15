package dev.hawk0f.clotheshelper.ml

import dev.hawk0f.clotheshelper.platform.IosModelRunner
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OnnxIosSmokeTest {
    @Test
    fun bundledModelsRunThroughObjectiveCInterop() = runTest {
        val runner = IosModelRunner()
        val mask = runner.run("u2netp.onnx", FloatArray(3 * 320 * 320), longArrayOf(1, 3, 320, 320))
        assertEquals(320 * 320, mask.size)
        assertTrue(mask.all { it.isFinite() })
        val vector = runner.run("mobileclip2_s0.onnx", FloatArray(3 * 256 * 256), longArrayOf(1, 3, 256, 256))
        assertEquals(512, vector.size)
        assertTrue(vector.all { it.isFinite() })
    }
}
