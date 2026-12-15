package dev.hawk0f.clotheshelper

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.hawk0f.clotheshelper.platform.JavaModelRunner
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnnxAndroidTest {
    @Test
    fun bundledModelsRunUsingAndroidRuntime() = runBlocking {
        val runner = JavaModelRunner()
        val mask = runner.run("u2netp.onnx", FloatArray(3 * 320 * 320), longArrayOf(1, 3, 320, 320))
        assertEquals(320 * 320, mask.size)
        assertTrue(mask.all { it.isFinite() })
        val vector = runner.run("mobileclip2_s0.onnx", FloatArray(3 * 256 * 256), longArrayOf(1, 3, 256, 256))
        assertEquals(512, vector.size)
        assertTrue(vector.all { it.isFinite() })
    }
}
