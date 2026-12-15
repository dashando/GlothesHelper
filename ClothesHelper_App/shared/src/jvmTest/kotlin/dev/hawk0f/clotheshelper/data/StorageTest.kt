package dev.hawk0f.clotheshelper.data

import androidx.room.Room
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.FilePhotoStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.*
import java.nio.file.Files

class StorageTest {
    @Test
    fun roomDataSurvivesReopening() = runBlocking {
        val directory = Files.createTempDirectory("clotheshelper-room").toFile()
        try {
            val path = directory.resolve("wardrobe.db").absolutePath
            val item = ClothingItem("one", "Рубашка", Category.TOP, GarmentColor.WHITE, Warmth.MILD, Style.SMART)
            val first = configureDatabase(Room.databaseBuilder<WardrobeDatabase>(path))
            RoomWardrobeRepository(first).save(item)
            val city = City(1, "Москва", "Россия", "", 55.75, 37.62, "Europe/Moscow")
            RoomCityStorage(first).save(city)
            first.close()
            val reopened = configureDatabase(Room.databaseBuilder<WardrobeDatabase>(path))
            try {
                assertEquals(listOf(item), RoomWardrobeRepository(reopened).items.first())
                assertEquals(city, RoomCityStorage(reopened).load())
                RoomWardrobeRepository(reopened).delete(item.id)
                assertTrue(RoomWardrobeRepository(reopened).items.first().isEmpty())
            } finally {
                reopened.close()
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsDamagedPhotoBeforeCreatingStoredFile() = runBlocking {
        val directory = Files.createTempDirectory("clotheshelper-photos").toFile()
        try {
            val storage = FilePhotoStorage(directory)
            assertFails { storage.import(ImportedPhoto(byteArrayOf(1, 2, 3), "broken.jpg")) }
            assertTrue(directory.listFiles().orEmpty().isEmpty())
        } finally {
            directory.deleteRecursively()
        }
    }
}
