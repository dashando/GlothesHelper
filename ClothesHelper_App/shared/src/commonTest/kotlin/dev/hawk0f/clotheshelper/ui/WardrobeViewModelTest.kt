package dev.hawk0f.clotheshelper.ui

import androidx.lifecycle.ViewModelStore
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.PlatformServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlin.test.*
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class WardrobeViewModelTest {
    private class Services : PlatformServices {
        val rows = MutableStateFlow<List<ClothingItem>>(emptyList())
        var failSave = false
        var savedPhotos = mutableSetOf<String>()
        var lastRecognitionMode: RecognitionMode? = null
        override val wardrobe = object : WardrobeRepository {
            override val items = rows
            override suspend fun save(item: ClothingItem) {
                check(!failSave) { "Storage full" }
                rows.value = rows.value.filterNot { it.id == item.id } + item
            }
            override suspend fun delete(id: String) {
                rows.value = rows.value.filterNot { it.id == id }
            }
        }
        override val photos = object : PhotoStorage {
            override suspend fun import(photo: ImportedPhoto): String {
                savedPhotos.add("photo")
                return "photo"
            }
            override suspend fun read(id: String) = byteArrayOf(1)
            override suspend fun delete(id: String) {
                savedPhotos.remove(id)
            }
        }
        override val recognizer = object : ClothingRecognizer {
            override suspend fun recognize(
                photo: ImportedPhoto,
                mode: RecognitionMode,
                progress: (String) -> Unit
            ): Recognition {
                lastRecognitionMode = mode
                return Recognition(
                    category = Category.TOP,
                    color = GarmentColor.BLUE,
                    categoryScore = 0.9f,
                    isPersonPhoto = mode == RecognitionMode.ON_PERSON,
                    detectedItems = listOf(
                        DetectedGarment(Category.TOP, GarmentColor.BLUE, 0.9f, "Верх"),
                        DetectedGarment(Category.BOTTOM, GarmentColor.BLACK, 0.85f, "Низ")
                    )
                )
            }
        }
        override val weather = object : WeatherRepository {
            override suspend fun searchCities(query: String) = emptyList<City>()
            override suspend fun forecast(city: City, date: String, hour: Int) = error("Offline")
        }
        override val trends = object : TrendsRepository {
            override suspend fun fetchTrends(season: Season, now: Instant, timezone: kotlinx.datetime.TimeZone) =
                dev.hawk0f.clotheshelper.data.SeasonTrendsCatalog.build(season, now, timezone, fromRemoteFeed = false)
        }
        override val cities = object : CityStorage {
            override suspend fun load(): City? = null
            override suspend fun save(city: City) = Unit
        }
        override val platformName = "Test"
    }

    @Test
    fun saveFailureKeepsDraftAndCleansUnreferencedPhoto() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val services = Services()
        val model = WardrobeViewModel(services)
        val store = ViewModelStore()
        store.put("wardrobe", model)
        try {
            services.failSave = true
            model.updateDraft { it.copy(name = "Shirt", photo = ImportedPhoto(byteArrayOf(1), "shirt.jpg")) }
            model.save()
            advanceUntilIdle()
            assertEquals("Shirt", model.state.value.draft.name)
            assertTrue(services.savedPhotos.isEmpty())
            assertTrue(services.rows.value.isEmpty())
            assertEquals(0, model.state.value.savedVersion)
            assertNotNull(model.state.value.error)
            services.failSave = false
            model.save()
            advanceUntilIdle()
            assertEquals("photo", services.rows.value.single().photoId)
            assertEquals(setOf("photo"), services.savedPhotos)
            assertEquals(1, model.state.value.savedVersion)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun tomorrowUsesCityDateRatherThanDeviceDate() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val fixedClock = object : Clock {
            override fun now() = Instant.parse("2026-10-02T23:30:00Z")
        }
        val model = WardrobeViewModel(Services(), fixedClock)
        val store = ViewModelStore()
        store.put("wardrobe", model)
        try {
            model.selectCity(City(1, "Tokyo", "Japan", "", 35.7, 139.7, "Asia/Tokyo"))
            assertEquals("2026-10-03", model.selectedDate())
            model.changeSelection { it.copy(tomorrow = true) }
            assertEquals("2026-10-04", model.selectedDate())
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun personPhotoRecognitionAllowsSelectingDetectedGarment() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val services = Services()
        val model = WardrobeViewModel(services)
        val store = ViewModelStore()
        store.put("wardrobe", model)
        try {
            model.setRecognitionMode(RecognitionMode.ON_PERSON)
            model.setPhoto(ImportedPhoto(byteArrayOf(1, 2, 3), "person.jpg"))
            advanceUntilIdle()
            assertEquals(RecognitionMode.ON_PERSON, services.lastRecognitionMode)
            assertEquals(Category.TOP, model.state.value.draft.category)
            assertEquals(GarmentColor.BLUE, model.state.value.draft.color)

            val bottom = model.state.value.recognition!!.detectedItems.last()
            model.applyDetectedGarment(bottom)
            assertEquals(Category.BOTTOM, model.state.value.draft.category)
            assertEquals(GarmentColor.BLACK, model.state.value.draft.color)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }
}
