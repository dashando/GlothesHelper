# Состояние разработки и верификации WARDROBE-AI

## Реализованные доработки
1. **Единое наименование и пакеты `WARDROBE-AI`**: обновлены `rootProject.name`, заголовки окон Desktop и Web (`wardrobe-ai.js`), установочный пакет `desktopApp` (`packageName = "WARDROBE-AI"`, Windows MSI `menuGroup` / `upgradeUuid`), Android (`applicationId = "dev.hawk0f.wardrobeai"`, `android:label = "WARDROBE-AI"`) и iOS (`CFBundleDisplayName = "WARDROBE-AI"`).
2. **Улучшенное определение цвета (CIE Lab)**: `ImageProcessing.classifyColor` и `dominantColor` переведены на перцептивное пространство CIE Lab с весами уверенности маски сегментации, центральным приоритетом и фильтрацией тонов кожи (`isSkinColor`).
3. **Распознавание отдельной вещи и одежды на человеке**: в `OfflineRecognizer` добавлены режимы `AUTO`, `STANDALONE`, `ON_PERSON`, автоматическое определение силуэта человека и зональный анализ (верх/верхняя одежда, низ, платье целиком, обувь) с интерактивным выбором найденных позиций в редакторе.
4. **Различия сценариев и участие аксессуаров**: в `RulesOutfitRecommender` разделены профили оценки и цветовых предпочтений для `WORK`, `DATE`, `STUDY`, `WALK` и `GYM`, а также добавлен выбор аксессуаров (`Category.ACCESSORY`) с учётом дождя, холода, ветра и стиля.
5. **Дизайн и демонстрационный гардероб**: интерфейс переработан в минималистичной редакционной палитре (`EditorialPalette`), добавлены лукбук-карточки комплектов (`OutfitLookbookCard`) и 18 позиций демонстрационного гардероба с реальными фотографиями в `composeResources/files/demo/`.
6. **Документация по ГОСТ**: подготовлены Руководство оператора (ГОСТ 19.505-79), Программа и методика испытаний (ГОСТ 19.301-79), Протокол приёмо-сдаточных испытаний и Акт сдачи-приёмки.

## Результаты сборки и автотестов (проверено на macOS aarch64)
- **Модульные и ONNX-тесты (`./gradlew :shared:jvmTest`)**: **BUILD SUCCESSFUL — 21 из 21 теста пройдены** (0 ошибок, 0 пропущенных):
  - `StorageTest`: 2 / 2
  - `WeatherTest`: 2 / 2
  - `RecommendationTest`: 9 / 9 (`occasionsProduceDistinctOutfits`, `accessoriesParticipateInOutfits` и др.)
  - `ImageProcessingTest`: 4 / 4 (определение цвета в CIE Lab, анализ силуэта на человеке, исключение кожи)
  - `OnnxSmokeTest`: 1 / 1 (инференс `u2netp.onnx` + `mobileclip2_s0.onnx` на JVM)
  - `WardrobeViewModelTest`: 3 / 3
- **Desktop-приложение (`./gradlew :desktopApp:createDistributable`)**: **BUILD SUCCESSFUL** (`desktopApp/build/compose/binaries/main/app/WARDROBE-AI.app`).
- **Веб-версия Kotlin/Wasm (`./gradlew :webApp:wasmJsBrowserDistribution`)**: **BUILD SUCCESSFUL** (`webApp/build/dist/wasmJs/productionExecutable/`, `wardrobe-ai.js`, `*.wasm`, `onnxruntime-web`, `mobileclip2_s0.onnx`).
- **Установочный пакет Windows (`.msi`), Android и iOS**: конфигурация подготовлена; сборка `.msi` и запуск на Android/iOS требуют запуска на целевой ОС Windows (WiX Toolset), Android SDK (через установленную `/Applications/Android Studio.app`) или Xcode соответственно.

## Среда сборки и ограничения
- Рабочая конфигурация Gradle настроена на Windows (`gradlew.bat`, `packageMsi`), macOS, Linux, Web Kotlin/Wasm, Android и iOS.
- Для локального запуска сборки на машине с VPN/IPv6-ограничениями в `gradle.properties`, `gradle-wrapper.properties` и `settings.gradle.kts` добавлены `preferIPv4Stack=true`, увеличенный таймаут сети и фильтрация групп `androidx`/`com.android`/`com.google` для репозитория `google()`.
