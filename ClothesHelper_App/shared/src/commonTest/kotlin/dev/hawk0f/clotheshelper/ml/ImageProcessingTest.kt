package dev.hawk0f.clotheshelper.ml

import dev.hawk0f.clotheshelper.domain.*
import kotlin.test.*

class ImageProcessingTest {
    @Test
    fun ignoresWhiteBackgroundWhenExtractingRedColor() {
        val image = PixelImage(320, 320, IntArray(320 * 320) { i ->
            if (i % 320 in 100..219 && i / 320 in 100..219) 0xFFCC2222.toInt() else 0xFFFFFFFF.toInt()
        })
        val mask = FloatArray(320 * 320) { i ->
            if (i % 320 in 100..219 && i / 320 in 100..219) 1f else 0f
        }
        assertEquals(GarmentColor.RED, ImageProcessing.dominantColor(image, mask))
    }

    @Test
    fun rejectsMaskWithoutForeground() {
        assertFailsWith<IllegalStateException> { ImageProcessing.foregroundBounds(FloatArray(320 * 320)) }
    }

    @Test
    fun distinguishesNeutralAndChromaticColorsInLabSpace() {
        assertEquals(GarmentColor.WHITE, ImageProcessing.classifyColor(0.98f, 0.98f, 0.98f))
        assertEquals(GarmentColor.WHITE, ImageProcessing.classifyColor(0.76f, 0.76f, 0.76f))
        assertEquals(GarmentColor.GRAY, ImageProcessing.classifyColor(0.55f, 0.55f, 0.55f))
        assertEquals(GarmentColor.BLACK, ImageProcessing.classifyColor(0.05f, 0.05f, 0.05f))
        assertEquals(GarmentColor.BLUE, ImageProcessing.classifyColor(0.1f, 0.3f, 0.8f))
        assertEquals(GarmentColor.BLUE, ImageProcessing.classifyColor(0.12f, 0.16f, 0.24f))
        assertEquals(GarmentColor.PURPLE, ImageProcessing.classifyColor(0.4f, 0.14f, 0.3f))
        assertEquals(GarmentColor.BROWN, ImageProcessing.classifyColor(0.45f, 0.24f, 0.16f))
        assertEquals(GarmentColor.BEIGE, ImageProcessing.classifyColor(0.82f, 0.74f, 0.62f))
        assertEquals(GarmentColor.PINK, ImageProcessing.classifyColor(0.92f, 0.65f, 0.72f))
        assertEquals(GarmentColor.GREEN, ImageProcessing.classifyColor(0.42f, 0.48f, 0.28f))
    }

    @Test
    fun detectsPersonSilhouetteAndExcludesSkinFromGarmentColor() {
        val pixels = IntArray(320 * 320) { 0xFFFFFFFF.toInt() }
        val mask = FloatArray(320 * 320) { 0f }
        for (y in 20..290) {
            for (x in 110..210) {
                mask[y * 320 + x] = 1f
                pixels[y * 320 + x] = when {
                    y < 70 -> 0xFFE5B293.toInt() // skin head/neck
                    y < 165 -> 0xFF28559A.toInt() // blue shirt torso
                    else -> 0xFF1F1F22.toInt() // black trousers
                }
            }
        }
        val image = PixelImage(320, 320, pixels)
        val bounds = ImageProcessing.foregroundBounds(mask)
        val detection = ImageProcessing.detectPerson(image, mask, bounds)
        assertTrue(detection.isPerson)
        assertTrue(detection.hasHeadZone)

        val torsoRegion = ForegroundBounds(bounds.left, 0.20f, bounds.right, 0.52f)
        val torsoBounds = ImageProcessing.regionForegroundBounds(mask, torsoRegion)!!
        assertEquals(GarmentColor.BLUE, ImageProcessing.dominantColor(image, mask, torsoBounds, excludeSkin = true))

        val lowerRegion = ForegroundBounds(bounds.left, 0.54f, bounds.right, 0.90f)
        val lowerBounds = ImageProcessing.regionForegroundBounds(mask, lowerRegion)!!
        assertEquals(GarmentColor.BLACK, ImageProcessing.dominantColor(image, mask, lowerBounds, excludeSkin = true))
    }
}
