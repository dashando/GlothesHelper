package dev.hawk0f.clotheshelper.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.hawk0f.clotheshelper.data.DemoData
import dev.hawk0f.clotheshelper.data.SeasonTrendsCatalog
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.PlatformServices
import dev.hawk0f.clotheshelper.platform.newId
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.datetime.*
import kotlin.time.Clock

data class ItemDraft(
    val original: ClothingItem? = null,
    val name: String = "",
    val category: Category = Category.TOP,
    val color: GarmentColor = GarmentColor.BLUE,
    val warmth: Warmth = Warmth.MILD,
    val style: Style = Style.CASUAL,
    val rainSuitable: Boolean = false,
    val photo: ImportedPhoto? = null,
    val removePhoto: Boolean = false,
    val autoFilledName: Boolean = false
)

data class AppState(
    val items: List<ClothingItem> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val demo: Boolean = false,
    val draft: ItemDraft = ItemDraft(),
    val recognitionMode: RecognitionMode = RecognitionMode.AUTO,
    val recognition: Recognition? = null,
    val recognizing: Boolean = false,
    val progress: String = "",
    val saving: Boolean = false,
    val savedVersion: Int = 0,
    val cities: List<City> = emptyList(),
    val searching: Boolean = false,
    val city: City? = null,
    val tomorrow: Boolean = false,
    val hour: Int = 12,
    val occasion: Occasion = Occasion.STUDY,
    val manualWeather: Boolean = false,
    val temperatureText: String = "15",
    val rain: Boolean = false,
    val windText: String = "3",
    val recommending: Boolean = false,
    val weather: WeatherConditions? = null,
    val result: RecommendationResult? = null,
    val trends: SeasonTrendsReport? = null,
    val trendsLoading: Boolean = false,
    val trendsUpdatedEpoch: Long = 0L,
    val selectedSeason: Season? = null
)

class WardrobeViewModel(private val services: PlatformServices, private val clock: Clock = Clock.System) : ViewModel() {
    private val mutableState = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = mutableState.asStateFlow()
    private var recognitionJob: Job? = null
    private var searchJob: Job? = null
    private var recommendationJob: Job? = null
    private var trendsJob: Job? = null
    private val recommender = RulesOutfitRecommender()
    private var savedCity: City? = null

    init {
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val initialSeason = Season.fromDate(now.toLocalDateTime(tz).date, null)
        mutableState.update { it.copy(trends = SeasonTrendsCatalog.build(initialSeason, now, tz)) }
        observeWardrobe()
        viewModelScope.launch {
            try {
                val restoredCity = services.cities.load()
                if (savedCity == null) savedCity = restoredCity
                restoredCity?.let { city ->
                    if (!state.value.demo && state.value.city == null) {
                        changeSelection { it.copy(city = city, hour = clock.now().toLocalDateTime(TimeZone.of(city.timezone)).hour) }
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showError("Не удалось восстановить выбранный город: ${error.message}")
            }
        }
        refreshTrends(force = true)
    }

    private fun observeWardrobe() {
        viewModelScope.launch {
            try {
                services.wardrobe.items.collect { items -> mutableState.update { it.copy(items = items, loading = false, result = null) } }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showError("Не удалось прочитать гардероб: ${error.message}")
                mutableState.update { it.copy(loading = false) }
            }
        }
    }

    fun clearError() = mutableState.update { it.copy(error = null) }
    fun showError(message: String) = mutableState.update { it.copy(error = message) }
    fun updateDraft(change: (ItemDraft) -> ItemDraft) = mutableState.update { it.copy(draft = change(it.draft)) }

    fun setRecognitionMode(mode: RecognitionMode) {
        mutableState.update { it.copy(recognitionMode = mode) }
        if (state.value.draft.photo != null && !state.value.recognizing) {
            recognize()
        }
    }

    fun applyDetectedGarment(garment: DetectedGarment) {
        mutableState.update { current ->
            val currentDraft = current.draft
            val shouldSuggestName = currentDraft.name.isBlank() || currentDraft.autoFilledName
            val suggestedName = if (shouldSuggestName) suggestedItemName(garment.category, garment.color) else currentDraft.name
            current.copy(
                draft = currentDraft.copy(
                    name = suggestedName,
                    category = garment.category,
                    color = garment.color,
                    autoFilledName = shouldSuggestName
                )
            )
        }
    }

    private fun suggestedItemName(category: Category, color: GarmentColor): String {
        val itemNoun = when (category) {
            Category.TOP -> "Верх"
            Category.BOTTOM -> "Брюки / юбка"
            Category.DRESS -> "Платье"
            Category.OUTERWEAR -> "Верхняя одежда"
            Category.SHOES -> "Обувь"
            Category.ACCESSORY -> "Аксессуар"
        }
        return "${color.title} · $itemNoun"
    }

    fun edit(item: ClothingItem? = null) {
        if (state.value.saving) return
        cancelRecognition()
        mutableState.update {
            it.copy(
                draft = if (item == null) ItemDraft() else ItemDraft(item, item.name, item.category, item.color, item.warmth, item.style, item.rainSuitable),
                recognition = null,
                error = null
            )
        }
    }

    fun applyTrendToDraft(category: Category, color: GarmentColor, name: String) {
        if (state.value.saving) return
        cancelRecognition()
        mutableState.update {
            it.copy(
                demo = false,
                draft = ItemDraft(
                    name = name,
                    category = category,
                    color = color,
                    warmth = when (activeSeason()) {
                        Season.WINTER -> Warmth.WARM
                        Season.SUMMER -> Warmth.LIGHT
                        Season.SPRING, Season.AUTUMN -> Warmth.MILD
                    },
                    style = Style.SMART,
                    autoFilledName = false
                ),
                recognition = null,
                error = null
            )
        }
    }

    fun activeTimezone(): TimeZone =
        state.value.city?.timezone?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: TimeZone.currentSystemDefault()

    fun activeSeason(): Season {
        state.value.selectedSeason?.let { return it }
        val tz = activeTimezone()
        val date = clock.now().toLocalDateTime(tz).date
        return Season.fromDate(date, state.value.city?.latitude)
    }

    fun selectSeason(season: Season?) {
        mutableState.update { it.copy(selectedSeason = season) }
        refreshTrends(force = true)
    }

    fun refreshTrends(force: Boolean = false) {
        val now = clock.now()
        val targetSeason = activeSeason()
        val current = state.value
        val stale = (now.epochSeconds - current.trendsUpdatedEpoch) >= 1800L
        if (!force && !stale && current.trends?.season == targetSeason) return
        trendsJob?.cancel()
        trendsJob = viewModelScope.launch {
            val tz = activeTimezone()
            mutableState.update {
                it.copy(
                    trendsLoading = true,
                    trends = it.trends?.takeIf { rep -> rep.season == targetSeason }
                        ?: SeasonTrendsCatalog.build(targetSeason, now, tz)
                )
            }
            try {
                val updated = services.trends.fetchTrends(targetSeason, now, tz)
                ensureActive()
                mutableState.update {
                    it.copy(
                        trends = updated,
                        trendsUpdatedEpoch = clock.now().epochSeconds
                    )
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
            } finally {
                if (isActive) mutableState.update { it.copy(trendsLoading = false) }
            }
        }
    }

    fun applyTrendOccasion(occasion: Occasion) {
        changeSelection { it.copy(occasion = occasion) }
        recommend()
    }

    fun setPhoto(photo: ImportedPhoto?) {
        if (photo == null) return
        cancelRecognition()
        updateDraft { it.copy(photo = photo, removePhoto = false) }
        recognize()
    }

    fun removePhoto() {
        cancelRecognition()
        mutableState.update { it.copy(draft = it.draft.copy(photo = null, removePhoto = true), recognition = null) }
    }

    fun cancelRecognition() {
        recognitionJob?.cancel()
        mutableState.update { it.copy(recognizing = false, progress = "") }
    }

    fun recognize() {
        val snapshot = state.value
        val photo = snapshot.draft.photo ?: return
        recognitionJob?.cancel()
        recognitionJob = viewModelScope.launch {
            mutableState.update { it.copy(recognizing = true, error = null, recognition = null) }
            try {
                val result = services.recognizer.recognize(photo, snapshot.recognitionMode) { message ->
                    if (isActive) mutableState.update { it.copy(progress = message) }
                }
                ensureActive()
                mutableState.update { current ->
                    val currentDraft = current.draft
                    val shouldSuggestName = currentDraft.name.isBlank() || currentDraft.autoFilledName
                    val suggestedName = if (shouldSuggestName) suggestedItemName(result.category, result.color) else currentDraft.name
                    val summary = if (result.isPersonPhoto && result.detectedItems.size > 1) {
                        "Распознана одежда на человеке (${result.detectedItems.size} поз.). Выберите нужную вещь или проверьте поля"
                    } else if (result.isPersonPhoto) {
                        "Распознана одежда на человеке. Проверьте категорию и цвет перед сохранением"
                    } else {
                        "Предложены категория и цвет. Проверьте их перед сохранением"
                    }
                    current.copy(
                        recognition = result,
                        draft = currentDraft.copy(
                            name = suggestedName,
                            category = result.category,
                            color = result.color,
                            autoFilledName = shouldSuggestName
                        ),
                        progress = summary
                    )
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showError("Фото не распознано: ${error.message}. Заполните карточку вручную")
            } finally {
                if (isActive) mutableState.update { it.copy(recognizing = false) }
            }
        }
    }

    fun save() {
        val snapshot = state.value
        if (snapshot.saving || snapshot.recognizing || snapshot.demo) return
        val draft = snapshot.draft
        if (draft.name.isBlank()) {
            showError("Введите название вещи")
            return
        }
        viewModelScope.launch {
            mutableState.update { it.copy(saving = true, error = null) }
            var importedId: String? = null
            withContext(NonCancellable) {
                try {
                    if (draft.photo != null) importedId = services.photos.import(draft.photo)
                    val photoId = importedId ?: draft.original?.photoId?.takeUnless { draft.removePhoto }
                    services.wardrobe.save(
                        ClothingItem(
                            draft.original?.id ?: newId(),
                            draft.name.trim(),
                            draft.category,
                            draft.color,
                            draft.warmth,
                            draft.style,
                            draft.rainSuitable,
                            photoId
                        )
                    )
                    val oldPhoto = draft.original?.photoId
                    if (oldPhoto != null && oldPhoto != photoId) runCatching { services.photos.delete(oldPhoto) }
                    mutableState.update { it.copy(savedVersion = it.savedVersion + 1, draft = ItemDraft(), recognition = null) }
                } catch (error: Exception) {
                    importedId?.let { id -> withContext(NonCancellable) { runCatching { services.photos.delete(id) } } }
                    if (error is CancellationException) throw error
                    showError("Вещь не сохранена: ${error.message}")
                } finally {
                    mutableState.update { it.copy(saving = false) }
                }
            }
        }
    }

    fun delete(item: ClothingItem) {
        if (state.value.demo) return
        viewModelScope.launch {
            try {
                services.wardrobe.delete(item.id)
                item.photoId?.let { services.photos.delete(it) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showError("Не удалось завершить удаление: ${error.message}")
            }
        }
    }

    fun toggleDemo(enabled: Boolean) {
        if (state.value.saving) return
        cancelRecognition()
        recommendationJob?.cancel()
        searchJob?.cancel()
        mutableState.update {
            it.copy(
                demo = enabled,
                city = if (enabled) DemoData.city else savedCity,
                result = null,
                weather = if (enabled) DemoData.weather else null,
                cities = emptyList(),
                recommending = false,
                searching = false
            )
        }
    }

    fun searchCities(query: String) {
        if (state.value.demo) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            mutableState.update { it.copy(searching = true, error = null, cities = emptyList()) }
            try {
                val cities = services.weather.searchCities(query)
                mutableState.update { it.copy(cities = cities, error = if (cities.isEmpty()) "Город не найден" else null) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showError("Поиск города недоступен: ${error.message}")
            } finally {
                if (isActive) mutableState.update { it.copy(searching = false) }
            }
        }
    }

    fun selectCity(city: City) {
        savedCity = city
        viewModelScope.launch {
            try {
                services.cities.save(city)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showError("Город выбран, но не сохранён: ${error.message}")
            }
        }
        val now = clock.now().toLocalDateTime(TimeZone.of(city.timezone))
        changeSelection { it.copy(city = city, cities = emptyList(), hour = now.hour) }
        refreshTrends(force = true)
    }

    fun changeSelection(change: (AppState) -> AppState) {
        recommendationJob?.cancel()
        mutableState.update { change(it).copy(result = null, weather = null, recommending = false) }
    }

    fun selectedDate(): String {
        val timezone = state.value.city?.timezone?.let(TimeZone::of) ?: TimeZone.currentSystemDefault()
        val today = clock.now().toLocalDateTime(timezone).date
        return (if (state.value.tomorrow) today.plus(1, DateTimeUnit.DAY) else today).toString()
    }

    fun recommend() {
        val snapshot = state.value
        recommendationJob?.cancel()
        recommendationJob = viewModelScope.launch {
            mutableState.update { it.copy(recommending = true, error = null, result = null) }
            try {
                val weather = when {
                    snapshot.demo -> DemoData.weather
                    snapshot.manualWeather -> {
                        val temperature = snapshot.temperatureText.replace(',', '.').toDoubleOrNull()
                        val wind = snapshot.windText.replace(',', '.').toDoubleOrNull()
                        require(temperature != null && temperature.isFinite() && temperature in -40.0..50.0) { "Температура должна быть от −40 до +50 °C" }
                        require(wind != null && wind.isFinite() && wind in 0.0..60.0) { "Ветер должен быть от 0 до 60 м/с" }
                        WeatherConditions(temperature, if (snapshot.rain) 100 else 0, wind, clock.now().epochSeconds, true)
                    }
                    else -> {
                        val city = snapshot.city ?: error("Выберите город или включите ручную погоду")
                        val date = selectedDate()
                        val target = LocalDate.parse(date).atTime(snapshot.hour, 0).toInstant(TimeZone.of(city.timezone))
                        require(target.epochSeconds >= clock.now().epochSeconds - 3600) { "Выберите время выхода, которое ещё не прошло" }
                        services.weather.forecast(city, date, snapshot.hour)
                    }
                }
                val result = withContext(Dispatchers.Default) {
                    recommender.recommend(if (snapshot.demo) DemoData.items else snapshot.items, weather, snapshot.occasion)
                }
                ensureActive()
                mutableState.update { it.copy(weather = weather, result = result) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showError("Не удалось подобрать комплект: ${error.message}. При отсутствии сети включите ручную погоду")
            } finally {
                if (isActive) mutableState.update { it.copy(recommending = false) }
            }
        }
    }
}
