# Состояние разработки и верификации WARDROBE-AI

## Реализованные доработки
1. **Единое наименование и пакеты `WARDROBE-AI`**: обновлены `rootProject.name`, заголовки окон Desktop и Web (`wardrobe-ai.js`), установочный пакет `desktopApp` (`packageName = "WARDROBE-AI"`, Windows MSI `menuGroup` / `upgradeUuid`), Android (`applicationId = "dev.hawk0f.wardrobeai"`, `android:label = "WARDROBE-AI"`) и iOS (`CFBundleDisplayName = "WARDROBE-AI"`).
2. **Улучшенное определение цвета (CIE Lab)**: `ImageProcessing.classifyColor` и `dominantColor` переведены на перцептивное пространство CIE Lab с весами уверенности маски сегментации, центральным приоритетом и фильтрацией тонов кожи (`isSkinColor`).
3. **Распознавание отдельной вещи и одежды на человеке**: в `OfflineRecognizer` добавлены режимы `AUTO`, `STANDALONE`, `ON_PERSON`, автоматическое определение силуэта человека и зональный анализ (верх/верхняя одежда, низ, платье целиком, обувь) с интерактивным выбором найденных позиций в редакторе.
4. **Различия сценариев и участие аксессуаров**: в `RulesOutfitRecommender` разделены профили оценки и цветовых предпочтений для `WORK`, `DATE`, `STUDY`, `WALK` и `GYM`, а также добавлен выбор аксессуаров (`Category.ACCESSORY`) с учётом дождя, холода, ветра и стиля.
5. **Дизайн и демонстрационный гардероб**: интерфейс переработан в минималистичной редакционной палитре (`EditorialPalette`), добавлены лукбук-карточки комплектов (`OutfitLookbookCard`) и 18 позиций демонстрационного гардероба с реальными фотографиями в `composeResources/files/demo/`.
6. **Документация по ГОСТ**: подготовлены Руководство оператора (ГОСТ 19.505-79), Программа и методика испытаний (ГОСТ 19.301-79), Протокол приёмо-сдаточных испытаний и Акт сдачи-приёмки.

## Среда сборки и ограничения
- Рабочая конфигурация Gradle настроена на Windows (`.github/workflows/build.yml`, `gradlew.bat`, `packageMsi`), macOS, Linux, Web Kotlin/Wasm, Android и iOS.
- Для локального запуска сборки на машине с VPN/IPv6-ограничениями в `gradle.properties` и `gradle-wrapper.properties` добавлены `preferIPv4Stack=true` и увеличенный таймаут сети.
