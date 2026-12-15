# WARDROBE-AI (Умный гардероб)

Кроссплатформенная система интеллектуального подбора одежды на **Compose Multiplatform (CMP)**: единая кодовая база в `shared` для **Desktop (Windows, macOS, Linux)**, **Android**, **iOS** и **Web (Kotlin/Wasm)**.

## Основные возможности

- **Цифровой шкаф**: локальное хранение гардероба в SQLite/Room (Desktop, Android, iOS) и IndexedDB (Web), фильтрация по 6 категориям, добавление, редактирование и удаление вещей с фотографиями.
- **Локальный AI-анализ (отдельная вещь и одежда на человеке)**:
  - Сегментация силуэта моделью `u2netp.onnx` и классификация категорий моделью `mobileclip2_s0.onnx` полностью на устройстве.
  - Режимы анализа: **Авто**, **Отдельная вещь**, **На человеке**.
  - При анализе фото на человеке система автоматически выделяет анатомические зоны (верх / верхняя одежда, низ, платье целиком, обувь), исключает тона кожи и предлагает интерактивный выбор обнаруженных вещей.
  - Перцептивное определение цвета в пространстве **CIE Lab** с весами маски и защитой от оттенков теней и фона.
- **Погода Open-Meteo и автономный режим**: поиск города, учёт часового пояса, выбор дня (сегодня/завтра) и часа выхода, ощущаемая температура, осадки и ветер; ручной ввод при отсутствии сети.
- **Умный подбор образов с учётом события и аксессуаров**:
  - Выраженные стилевые и цветовые правила для событий **«Работа»**, **«Свидание»**, **«Учёба»**, **«Прогулка»** и **«Спортзал»**.
  - Полноценное участие аксессуаров (`ACCESSORY`: сумки, шарфы, часы, очки и т.д.) с учётом дождя, холода, ветра и цветовой гармонии.
  - Лукбук-представление готовых комплектов (`01.`, `02.`, `03.`) с цветовой палитрой, карточками вещей и подробным обоснованием.
- **Демонстрационный гардероб с реальными фотографиями**: встроенная коллекция из 18 реальных вещей с фотографиями (доступна по тумблеру «Демо» без изменения личной базы данных).

## Структура проекта

| Модуль | Назначение |
|---|---|
| `shared/commonMain` | Compose Material 3 UI (`WARDROBE-AI`), ViewModel/StateFlow, навигация, доменные модели, погода, подбор образов, обработка изображений и распознавание |
| `shared/persistedMain` | Room и BundledSQLiteDriver для Desktop, Android и iOS |
| `shared/javaMain` | Файловое хранилище фото и JVM ONNX Runtime |
| `shared/androidMain` | Android Photo Picker, Bitmap/EXIF, Ktor OkHttp |
| `shared/iosMain` | PHPicker, NSData, ONNX Objective-C interop, Ktor Darwin |
| `shared/jvmMain` | Системный выбор файлов, ImageIO, Ktor OkHttp, путь данных `WARDROBE-AI` |
| `shared/wasmJsMain` | IndexedDB bridge, Web Worker ONNX Runtime, Service Worker для офлайн-режима |
| `androidApp`, `iosApp`, `desktopApp`, `webApp` | Платформенные точки входа (`WARDROBE-AI`) |
| `models` | Веса `u2netp.onnx`, `mobileclip2_s0.onnx`, векторы категорий и SHA-256 `manifest.json` |
| `docs/gost` | Комплект документации по ГОСТ ЕСПД (Руководство оператора ГОСТ 19.505-79, ПМИ ГОСТ 19.301-79, протокол и акт приёмки) |

## Работа в Android Studio и сборка

Рекомендуемая среда разработки — **Android Studio** (устанавливается через **JetBrains Toolbox**), поддерживающая проекты Compose Multiplatform из коробки.

### Требования
- JDK 17+ (для Gradle Daemon в `gradle-daemon-jvm.properties` используется JDK 25 или совместимая установка через toolchain).
- Android SDK (platform 37, Build Tools) для сборки `:androidApp`.
- macOS + Xcode + CocoaPods для сборки `:iosApp`.

### Запуск и упаковка

**Desktop (Windows / macOS / Linux):**
```bash
./gradlew :desktopApp:run
./gradlew :desktopApp:packageDistributionForCurrentOS
```
На Windows команда `./gradlew.bat :desktopApp:packageMsi` формирует установщик `WARDROBE-AI-1.0.0.msi` в `desktopApp/build/compose/binaries/main/msi/`.

**Android:**
```bash
./gradlew :androidApp:assembleDebug
```
Приложение собирается с `applicationId = "dev.hawk0f.wardrobeai"` и именем `WARDROBE-AI`.

**Web (Kotlin/Wasm):**
```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
./gradlew :webApp:wasmJsBrowserDistribution
```

**Тестирование общей логики и моделей:**
```bash
./gradlew :shared:jvmTest
```
