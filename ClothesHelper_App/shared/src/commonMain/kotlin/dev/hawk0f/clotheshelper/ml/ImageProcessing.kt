package dev.hawk0f.clotheshelper.ml

import dev.hawk0f.clotheshelper.domain.*
import kotlin.math.*

data class ForegroundBounds(val left: Float, val top: Float, val right: Float, val bottom: Float)

data class PersonDetection(val isPerson: Boolean, val hasHeadZone: Boolean)

private data class LabColor(val l: Float, val a: Float, val b: Float) {
    val chroma: Float get() = hypot(a, b)
}

object ImageProcessing {
    fun segmentationInput(image: PixelImage): FloatArray {
        val result = FloatArray(3 * 320 * 320)
        val maximum = image.argb.maxOf { maxOf(it shr 16 and 255, it shr 8 and 255, it and 255) }.coerceAtLeast(1).toFloat()
        val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
        val std = floatArrayOf(0.229f, 0.224f, 0.225f)
        for (y in 0 until 320) {
            for (x in 0 until 320) {
                val rgb = sample(image, (x + 0.5f) / 320, (y + 0.5f) / 320)
                for (c in 0..2) result[c * 320 * 320 + y * 320 + x] = (rgb[c] / maximum - mean[c]) / std[c]
            }
        }
        return result
    }

    fun foregroundBounds(mask: FloatArray): ForegroundBounds {
        val minimum = mask.minOrNull() ?: 0f
        val maximum = mask.maxOrNull() ?: 0f
        check(maximum - minimum > 0.05f) { "Не удалось выделить вещь. Используйте фото вещи или человека в одежде" }
        val threshold = minimum + (maximum - minimum) * 0.5f
        val foreground = mask.indices.filter { mask[it] >= threshold }
        check(foreground.size >= mask.size / 100) { "Объект слишком мал в кадре" }
        return ForegroundBounds(
            (foreground.minOf { it % 320 } / 320f - 0.04f).coerceAtLeast(0f),
            (foreground.minOf { it / 320 } / 320f - 0.04f).coerceAtLeast(0f),
            ((foreground.maxOf { it % 320 } + 1) / 320f + 0.04f).coerceAtMost(1f),
            ((foreground.maxOf { it / 320 } + 1) / 320f + 0.04f).coerceAtMost(1f)
        )
    }

    fun regionForegroundBounds(mask: FloatArray, region: ForegroundBounds, minPixels: Int = 70): ForegroundBounds? {
        val minimum = mask.minOrNull() ?: 0f
        val maximum = mask.maxOrNull() ?: 0f
        if (maximum - minimum <= 0.05f) return null
        val threshold = minimum + (maximum - minimum) * 0.45f
        val xStart = (region.left * 320f).toInt().coerceIn(0, 319)
        val xEnd = (region.right * 320f).toInt().coerceIn(xStart + 1, 320)
        val yStart = (region.top * 320f).toInt().coerceIn(0, 319)
        val yEnd = (region.bottom * 320f).toInt().coerceIn(yStart + 1, 320)

        var minX = 320
        var maxX = -1
        var minY = 320
        var maxY = -1
        var count = 0
        for (y in yStart until yEnd) {
            val rowOffset = y * 320
            for (x in xStart until xEnd) {
                if (mask[rowOffset + x] >= threshold) {
                    count++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (count < minPixels || maxX < minX || maxY < minY) return null
        return ForegroundBounds(
            (minX / 320f - 0.025f).coerceAtLeast(region.left),
            (minY / 320f - 0.025f).coerceAtLeast(region.top),
            ((maxX + 1) / 320f + 0.025f).coerceAtMost(region.right),
            ((maxY + 1) / 320f + 0.025f).coerceAtMost(region.bottom)
        )
    }

    fun detectPerson(image: PixelImage, mask: FloatArray, bounds: ForegroundBounds): PersonDetection {
        val minimum = mask.minOrNull() ?: 0f
        val maximum = mask.maxOrNull() ?: 1f
        val threshold = minimum + (maximum - minimum) * 0.5f
        val boxWidth = (bounds.right - bounds.left).coerceAtLeast(0.01f)
        val boxHeight = (bounds.bottom - bounds.top).coerceAtLeast(0.01f)
        val pixelAspect = (boxHeight * image.height) / (boxWidth * image.width)

        var topTotal = 0
        var topSkin = 0
        var allTotal = 0
        var allSkin = 0
        var lowerTotal = 0
        var lowerGrid = 0

        for (gy in 0 until 80) {
            val ny = bounds.top + (gy + 0.5f) / 80f * boxHeight
            val my = (ny * 320f).toInt().coerceIn(0, 319)
            val relY = (gy + 0.5f) / 80f
            for (gx in 0 until 80) {
                val nx = bounds.left + (gx + 0.5f) / 80f * boxWidth
                val mx = (nx * 320f).toInt().coerceIn(0, 319)
                if (relY >= 0.55f) lowerGrid++
                if (mask[my * 320 + mx] >= threshold) {
                    allTotal++
                    if (relY >= 0.55f) lowerTotal++
                    val rgb = sample(image, nx, ny)
                    val skin = isSkinColor(rgb[0] / 255f, rgb[1] / 255f, rgb[2] / 255f)
                    if (skin) allSkin++
                    if (relY <= 0.22f) {
                        topTotal++
                        if (skin) topSkin++
                    }
                }
            }
        }
        val topSkinRatio = if (topTotal > 0) topSkin.toFloat() / topTotal else 0f
        val totalSkinRatio = if (allTotal > 0) allSkin.toFloat() / allTotal else 0f
        val lowerCoverage = if (lowerGrid > 0) lowerTotal.toFloat() / lowerGrid else 0f

        val hasHeadZone = topSkinRatio >= 0.09f && boxHeight >= 0.40f
        val isPerson = hasHeadZone ||
            (totalSkinRatio >= 0.045f && boxHeight >= 0.48f && pixelAspect >= 1.12f) ||
            (pixelAspect >= 1.65f && boxHeight >= 0.65f && lowerCoverage >= 0.20f)
        return PersonDetection(isPerson = isPerson, hasHeadZone = hasHeadZone)
    }

    fun classificationInput(image: PixelImage, bounds: ForegroundBounds): FloatArray {
        val result = FloatArray(3 * 256 * 256)
        val cropWidth = (bounds.right - bounds.left) * image.width
        val cropHeight = (bounds.bottom - bounds.top) * image.height
        val side = max(cropWidth, cropHeight).coerceAtLeast(1f)
        val centerX = (bounds.left + bounds.right) * image.width / 2
        val centerY = (bounds.top + bounds.bottom) * image.height / 2
        for (y in 0 until 256) {
            for (x in 0 until 256) {
                val sourceX = (centerX + ((x + 0.5f) / 256 - 0.5f) * side) / image.width
                val sourceY = (centerY + ((y + 0.5f) / 256 - 0.5f) * side) / image.height
                val rgb = if (sourceX in 0f..1f && sourceY in 0f..1f) sample(image, sourceX, sourceY) else floatArrayOf(255f, 255f, 255f)
                for (c in 0..2) result[c * 256 * 256 + y * 256 + x] = rgb[c] / 255f
            }
        }
        return result
    }

    fun dominantColor(
        image: PixelImage,
        mask: FloatArray,
        bounds: ForegroundBounds? = null,
        excludeSkin: Boolean = false
    ): GarmentColor {
        val minimum = mask.minOrNull() ?: 0f
        val maximum = mask.maxOrNull() ?: 1f
        val range = (maximum - minimum).coerceAtLeast(1e-4f)
        val threshold = minimum + range * 0.58f

        val region = bounds ?: ForegroundBounds(0f, 0f, 1f, 1f)
        val regionWidth = (region.right - region.left).coerceAtLeast(0.01f)
        val regionHeight = (region.bottom - region.top).coerceAtLeast(0.01f)
        val centerX = (region.left + region.right) * 0.5f
        val centerY = (region.top + region.bottom) * 0.5f
        val halfW = (regionWidth * 0.5f).coerceAtLeast(0.01f)
        val halfH = (regionHeight * 0.5f).coerceAtLeast(0.01f)

        val primaryWeights = GarmentColor.entries.associateWith { 0.0 }.toMutableMap()
        val fallbackWeights = GarmentColor.entries.associateWith { 0.0 }.toMutableMap()
        var primarySum = 0.0
        var fallbackSum = 0.0

        val grid = 128
        for (gy in 0 until grid) {
            val ny = region.top + (gy + 0.5f) / grid * regionHeight
            val my = (ny * 320f).toInt().coerceIn(0, 319)
            val dy = abs(ny - centerY) / halfH
            for (gx in 0 until grid) {
                val nx = region.left + (gx + 0.5f) / grid * regionWidth
                val mx = (nx * 320f).toInt().coerceIn(0, 319)
                val maskVal = mask[my * 320 + mx]
                if (maskVal >= threshold) {
                    val rgb = sample(image, nx, ny)
                    val r = rgb[0] / 255f
                    val g = rgb[1] / 255f
                    val b = rgb[2] / 255f
                    val dx = abs(nx - centerX) / halfW
                    val confidenceWeight = ((maskVal - threshold) / (maximum - threshold).coerceAtLeast(1e-4f)).toDouble().pow(1.3)
                    val spatialWeight = (1.0 - 0.30 * dx - 0.15 * dy).coerceAtLeast(0.25)
                    val weight = confidenceWeight * spatialWeight
                    val color = classifyColor(r, g, b)
                    fallbackWeights[color] = fallbackWeights.getValue(color) + weight
                    fallbackSum += weight
                    if (!excludeSkin || !isSkinColor(r, g, b)) {
                        primaryWeights[color] = primaryWeights.getValue(color) + weight
                        primarySum += weight
                    }
                }
            }
        }
        val activeWeights = if (primarySum >= fallbackSum * 0.18 && primarySum > 0.0) primaryWeights else fallbackWeights
        return activeWeights.maxBy { it.value }.key
    }

    fun isSkinColor(r: Float, g: Float, b: Float): Boolean {
        val r255 = r * 255f
        val g255 = g * 255f
        val b255 = b * 255f
        val y = 0.299f * r255 + 0.587f * g255 + 0.114f * b255
        val cb = 128f - 0.168736f * r255 - 0.331264f * g255 + 0.5f * b255
        val cr = 128f + 0.5f * r255 - 0.418688f * g255 - 0.081312f * b255
        return y > 55f && cb in 77f..127f && cr in 133f..175f &&
            r255 > g255 && r255 > b255 && (r255 - g255) >= 12f
    }

    fun classifyColor(r: Float, g: Float, b: Float): GarmentColor {
        val rc = r.coerceIn(0f, 1f)
        val gc = g.coerceIn(0f, 1f)
        val bc = b.coerceIn(0f, 1f)
        val lab = rgbToLab(rc, gc, bc)

        val high = maxOf(rc, gc, bc)
        val low = minOf(rc, gc, bc)
        val delta = high - low
        val saturation = if (high == 0f) 0f else delta / high
        var hue = if (delta < 1e-5f) 0f else when (high) {
            rc -> ((gc - bc) / delta) % 6
            gc -> (bc - rc) / delta + 2
            else -> (rc - gc) / delta + 4
        } * 60f
        if (hue < 0f) hue += 360f

        // Preserve deep navy / dark indigo before black cutoff
        if (lab.b <= -8f && lab.b < lab.a - 2f && lab.l >= 11f && hue in 190f..260f) {
            return GarmentColor.BLUE
        }

        // Deep blacks and near-black charcoal
        if (lab.l < 20f || (lab.l < 31f && lab.chroma < 10f)) {
            return GarmentColor.BLACK
        }

        // Neutral whites, grays, and warm beiges
        if (lab.chroma < 11.5f) {
            return when {
                lab.l >= 70f -> GarmentColor.WHITE
                lab.l >= 31f -> GarmentColor.GRAY
                else -> GarmentColor.BLACK
            }
        }
        if (lab.l in 56f..91f && lab.b >= 6.5f && lab.a in -4f..14f && lab.chroma in 8f..32f && hue in 22f..64f) {
            return GarmentColor.BEIGE
        }
        if (saturation < 0.14f && lab.l >= 72f) {
            return GarmentColor.WHITE
        }
        if (saturation < 0.13f && lab.l in 31f..72f) {
            return GarmentColor.GRAY
        }

        // Olive & sage greens even when warm-shifted
        if (lab.a < -3.5f && lab.b > 3f && hue in 65f..172f) {
            return GarmentColor.GREEN
        }

        // Earthy browns (distinguished from vivid red and bright yellow)
        if (hue in 4f..50f && lab.l < 55f && lab.a < 42f && !(hue < 14f && lab.a > 36f && saturation > 0.65f)) {
            return GarmentColor.BROWN
        }
        if (hue in 18f..55f && saturation < 0.44f && lab.l >= 55f) {
            return GarmentColor.BEIGE
        }

        // Pinks (light/medium-light rose, coral pink, dusty pink) vs vivid reds
        if (lab.l >= 50f && lab.a >= 14f && (hue >= 305f || hue <= 18f) && (saturation < 0.72f || lab.l >= 65f)) {
            return GarmentColor.PINK
        }

        return when {
            hue < 18f || hue >= 340f -> GarmentColor.RED
            hue < 72f -> GarmentColor.YELLOW
            hue < 172f -> GarmentColor.GREEN
            hue < 258f -> GarmentColor.BLUE
            else -> GarmentColor.PURPLE
        }
    }

    private fun rgbToLab(r: Float, g: Float, b: Float): LabColor {
        fun linear(c: Float): Float = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        val rl = linear(r)
        val gl = linear(g)
        val bl = linear(b)
        val x = (0.4124564f * rl + 0.3575761f * gl + 0.1804375f * bl) / 0.95047f
        val y = (0.2126729f * rl + 0.7151522f * gl + 0.0721750f * bl) / 1.00000f
        val z = (0.0193339f * rl + 0.1191920f * gl + 0.9503041f * bl) / 1.08883f
        fun f(t: Float): Float = if (t > 0.008856f) cbrt(t) else 7.787f * t + 16f / 116f
        val fx = f(x)
        val fy = f(y)
        val fz = f(z)
        return LabColor(
            l = 116f * fy - 16f,
            a = 500f * (fx - fy),
            b = 200f * (fy - fz)
        )
    }

    private fun sample(image: PixelImage, nx: Float, ny: Float): FloatArray {
        val x = (nx * image.width - 0.5f).coerceIn(0f, (image.width - 1).toFloat())
        val y = (ny * image.height - 0.5f).coerceIn(0f, (image.height - 1).toFloat())
        val x0 = x.toInt()
        val y0 = y.toInt()
        val x1 = (x0 + 1).coerceAtMost(image.width - 1)
        val y1 = (y0 + 1).coerceAtMost(image.height - 1)
        fun channel(shift: Int): Float {
            fun value(px: Int, py: Int) = (image.argb[py * image.width + px] shr shift and 255).toFloat()
            val a = value(x0, y0) * (1 - (x - x0)) + value(x1, y0) * (x - x0)
            val b = value(x0, y1) * (1 - (x - x0)) + value(x1, y1) * (x - x0)
            return a * (1 - (y - y0)) + b * (y - y0)
        }
        return floatArrayOf(channel(16), channel(8), channel(0))
    }
}
