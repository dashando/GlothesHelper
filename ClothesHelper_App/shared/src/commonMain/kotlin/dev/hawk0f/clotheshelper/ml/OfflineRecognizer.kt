package dev.hawk0f.clotheshelper.ml

import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.decodePixels
import dev.hawk0f.clotheshelper.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.sqrt

@Serializable
data class CategoryVectors(val categories: List<String>, val vectors: List<List<Float>>)

class OfflineRecognizer(private val runner: ModelRunner) : ClothingRecognizer {

    private data class ZoneResult(
        val zoneLabel: String,
        val bounds: ForegroundBounds,
        val color: GarmentColor,
        val scores: Map<Category, Float>
    ) {
        val bestCategory: Category get() = scores.maxBy { it.value }.key
        val bestScore: Float get() = scores.getValue(bestCategory)
    }

    override suspend fun recognize(
        photo: ImportedPhoto,
        mode: RecognitionMode,
        progress: (String) -> Unit
    ): Recognition = withContext(Dispatchers.Default) {
        progress("Подготавливаем фотографию…")
        val image = decodePixels(photo.bytes)

        progress("Выделяем объект на фотографии…")
        val mask = runner.run("u2netp.onnx", ImageProcessing.segmentationInput(image), longArrayOf(1, 3, 320, 320))
        check(mask.size == 320 * 320) { "Некорректный результат сегментации" }
        val bounds = ImageProcessing.foregroundBounds(mask)

        val references = Json.decodeFromString<CategoryVectors>(
            Res.readBytes("files/models/categories.json").decodeToString()
        )

        suspend fun classifyZone(zoneLabel: String, zoneBounds: ForegroundBounds): ZoneResult {
            val input = ImageProcessing.classificationInput(image, zoneBounds)
            val vector = runner.run("mobileclip2_s0.onnx", input, longArrayOf(1, 3, 256, 256))
            val norm = sqrt(vector.sumOf { (it * it).toDouble() }).toFloat()
            check(norm > 0 && references.vectors.all { it.size == vector.size }) { "Несовместимые модели распознавания" }
            val scores = references.categories.indices.associate { idx ->
                val cat = Category.valueOf(references.categories[idx])
                val ref = references.vectors[idx]
                val score = vector.indices.sumOf { (vector[it] / norm * ref[it]).toDouble() }.toFloat()
                cat to score
            }
            val color = ImageProcessing.dominantColor(image, mask, zoneBounds, excludeSkin = true)
            return ZoneResult(zoneLabel, zoneBounds, color, scores)
        }

        val detection = ImageProcessing.detectPerson(image, mask, bounds)
        val usePersonPipeline = when (mode) {
            RecognitionMode.STANDALONE -> false
            RecognitionMode.ON_PERSON -> true
            RecognitionMode.AUTO -> detection.isPerson
        }

        if (!usePersonPipeline) {
            progress("Определяем категорию и цвет вещи…")
            val zone = classifyZone("Вещь целиком", bounds)
            val garment = DetectedGarment(zone.bestCategory, zone.color, zone.bestScore, zone.zoneLabel)
            return@withContext Recognition(
                category = zone.bestCategory,
                color = zone.color,
                categoryScore = zone.bestScore,
                isPersonPhoto = false,
                detectedItems = listOf(garment)
            )
        }

        progress("Обнаружен человек: анализируем зоны одежды…")
        val boxW = (bounds.right - bounds.left).coerceAtLeast(0.05f)
        val boxH = (bounds.bottom - bounds.top).coerceAtLeast(0.05f)
        val torsoStart = bounds.top + boxH * (if (detection.hasHeadZone) 0.16f else 0.03f)
        val sidePad = boxW * 0.06f
        val left = (bounds.left + sidePad).coerceAtMost(bounds.right - 0.05f)
        val right = (bounds.right - sidePad).coerceAtLeast(left + 0.05f)

        val upperRegion = ForegroundBounds(left, torsoStart, right, (bounds.top + boxH * 0.54f).coerceAtMost(bounds.bottom))
        val lowerRegion = if (boxH >= 0.46f) {
            ForegroundBounds(left, bounds.top + boxH * 0.45f, right, (bounds.top + boxH * 0.88f).coerceAtMost(bounds.bottom))
        } else null
        val fullBodyRegion = if (boxH >= 0.50f) {
            ForegroundBounds(left, torsoStart, right, (bounds.top + boxH * 0.86f).coerceAtMost(bounds.bottom))
        } else null
        val shoesRegion = if (bounds.bottom >= 0.68f && boxH >= 0.56f) {
            ForegroundBounds(bounds.left, bounds.top + boxH * 0.78f, bounds.right, bounds.bottom)
        } else null

        val upperBounds = ImageProcessing.regionForegroundBounds(mask, upperRegion)
        val lowerBounds = lowerRegion?.let { ImageProcessing.regionForegroundBounds(mask, it) }
        val fullBounds = fullBodyRegion?.let { ImageProcessing.regionForegroundBounds(mask, it) }
        val shoesBounds = shoesRegion?.let { ImageProcessing.regionForegroundBounds(mask, it, minPixels = 45) }

        val upperZone = upperBounds?.let { classifyZone("Верхняя зона", it) }
        val lowerZone = lowerBounds?.let { classifyZone("Нижняя зона", it) }
        val fullZone = fullBounds?.let { classifyZone("Силуэт целиком", it) }
        val shoesZone = shoesBounds?.let { classifyZone("Обувь", it) }

        val detected = mutableListOf<DetectedGarment>()

        // Check if full body looks like a dress or long outerwear
        val fullDressScore = fullZone?.scores?.get(Category.DRESS) ?: -1f
        val fullOuterScore = fullZone?.scores?.get(Category.OUTERWEAR) ?: -1f
        val upperTopScore = upperZone?.scores?.get(Category.TOP) ?: -1f
        val lowerBottomScore = lowerZone?.scores?.get(Category.BOTTOM) ?: -1f
        val isLikelyDress = fullZone != null &&
            fullZone.bestCategory == Category.DRESS &&
            fullDressScore >= 0.18f &&
            fullDressScore >= upperTopScore - 0.015f

        if (isLikelyDress && fullZone != null) {
            detected += DetectedGarment(Category.DRESS, fullZone.color, fullDressScore, "Платье")
        } else {
            if (upperZone != null) {
                val upperCandidates = listOf(Category.TOP, Category.OUTERWEAR, Category.DRESS)
                val bestUpper = upperCandidates.maxBy { upperZone.scores.getValue(it) }
                val bestUpperScore = upperZone.scores.getValue(bestUpper)
                val chosenCategory = if (upperZone.bestScore - bestUpperScore > 0.05f) upperZone.bestCategory else bestUpper
                val chosenScore = upperZone.scores.getValue(chosenCategory)
                val label = when (chosenCategory) {
                    Category.OUTERWEAR -> "Верхняя одежда"
                    Category.DRESS -> "Платье"
                    else -> "Верх"
                }
                detected += DetectedGarment(chosenCategory, upperZone.color, chosenScore, label)
            }
            if (lowerZone != null) {
                val bottomScore = lowerZone.scores.getValue(Category.BOTTOM)
                if (lowerZone.bestCategory == Category.BOTTOM || lowerZone.bestScore - bottomScore <= 0.04f) {
                    detected += DetectedGarment(Category.BOTTOM, lowerZone.color, bottomScore, "Брюки / юбка")
                }
            }
        }

        if (fullZone != null && fullZone.bestCategory == Category.OUTERWEAR && fullOuterScore >= 0.21f &&
            detected.none { it.category == Category.OUTERWEAR }
        ) {
            detected += DetectedGarment(Category.OUTERWEAR, fullZone.color, fullOuterScore, "Верхняя одежда")
        }

        if (shoesZone != null) {
            val shoesScore = shoesZone.scores.getValue(Category.SHOES)
            if (shoesZone.bestCategory == Category.SHOES || shoesZone.bestScore - shoesScore <= 0.03f) {
                detected += DetectedGarment(Category.SHOES, shoesZone.color, shoesScore, "Обувь")
            }
        }

        if (detected.isEmpty()) {
            val fallback = fullZone ?: upperZone ?: classifyZone("Объект на фото", bounds)
            detected += DetectedGarment(fallback.bestCategory, fallback.color, fallback.bestScore, fallback.zoneLabel)
        }

        val unique = detected
            .groupBy { it.category }
            .values
            .map { group -> group.maxBy { it.categoryScore } }
            .sortedByDescending { it.categoryScore }

        val primary = unique.firstOrNull { it.category != Category.SHOES } ?: unique.first()
        Recognition(
            category = primary.category,
            color = primary.color,
            categoryScore = primary.categoryScore,
            isPersonPhoto = true,
            detectedItems = unique
        )
    }
}
