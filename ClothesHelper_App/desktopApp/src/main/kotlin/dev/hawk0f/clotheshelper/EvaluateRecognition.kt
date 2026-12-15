package dev.hawk0f.clotheshelper

import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.ml.OfflineRecognizer
import dev.hawk0f.clotheshelper.platform.JavaModelRunner
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.system.measureTimeMillis

@Serializable
private data class EvaluationLabel(val file: String, val category: Category, val color: GarmentColor)

fun evaluateRecognition(arguments: Array<String>) = runBlocking {
    require(arguments.size == 1) { "Provide the evaluation directory" }
    val directory = File(arguments[0])
    val json = Json { ignoreUnknownKeys = true }
    val labels = json.decodeFromString<List<EvaluationLabel>>(File(directory, "labels.json").readText())
    val recognizer = OfflineRecognizer(JavaModelRunner())
    var categories = 0
    var colors = 0
    var failures = 0
    val rows = mutableListOf<String>()
    val elapsed = measureTimeMillis {
        labels.forEach { label ->
            try {
                val result = recognizer.recognize(ImportedPhoto(File(directory, label.file).readBytes(), label.file)) {}
                if (result.category == label.category) categories++
                if (result.color == label.color) colors++
                rows.add("| ${label.file} | ${label.category} | ${result.category} | ${label.color} | ${result.color} |")
            } catch (error: Exception) {
                failures++
                rows.add("| ${label.file} | ${label.category} | ERROR | ${label.color} | ERROR |")
            }
        }
    }
    val report = buildString {
        appendLine("# Оценка локального распознавания")
        appendLine()
        appendLine("Фотографий: ${labels.size}. Категория: $categories/${labels.size}. Цвет: $colors/${labels.size}. Ошибки: $failures.")
        appendLine("Общее время: ${elapsed} мс. Измерение включает первое создание сессий; это не оценка скорости на телефоне или в браузере.")
        appendLine("Товарные фотографии 60×80 пикселей из Fashion Product Images (Small). Результат не доказывает качество на пользовательских снимках.")
        appendLine()
        appendLine("| Файл | Категория эталон | Категория результат | Цвет эталон | Цвет результат |")
        appendLine("|---|---|---|---|---|")
        rows.forEach { appendLine(it) }
    }
    File(directory, "report.md").writeText(report)
    println(report.lineSequence().take(6).joinToString("\n"))
}

object RecognitionEvaluation {
    @JvmStatic
    fun main(arguments: Array<String>) {
        evaluateRecognition(arguments)
    }
}
