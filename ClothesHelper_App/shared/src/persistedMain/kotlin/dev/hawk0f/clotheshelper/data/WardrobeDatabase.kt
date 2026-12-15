package dev.hawk0f.clotheshelper.data

import androidx.room.*
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.hawk0f.clotheshelper.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.map

@Entity(tableName = "clothing")
data class ClothingEntity(@PrimaryKey val id: String, val payload: String)

@Dao
interface ClothingDao {
    @Query("SELECT * FROM clothing ORDER BY id")
    fun observe(): kotlinx.coroutines.flow.Flow<List<ClothingEntity>>
    @Upsert
    suspend fun save(entity: ClothingEntity)
    @Query("DELETE FROM clothing WHERE id = :id")
    suspend fun delete(id: String)
}

@Entity(tableName = "selected_city")
data class CityEntity(@PrimaryKey val slot: Int = 0, val payload: String)

@Dao
interface CityDao {
    @Query("SELECT * FROM selected_city WHERE slot = 0")
    suspend fun load(): CityEntity?
    @Upsert
    suspend fun save(entity: CityEntity)
}

@Database(entities = [ClothingEntity::class, CityEntity::class], version = 1, exportSchema = true)
@ConstructedBy(WardrobeDatabaseConstructor::class)
abstract class WardrobeDatabase : RoomDatabase() {
    abstract fun clothing(): ClothingDao
    abstract fun cities(): CityDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object WardrobeDatabaseConstructor : RoomDatabaseConstructor<WardrobeDatabase> {
    override fun initialize(): WardrobeDatabase
}

fun configureDatabase(builder: RoomDatabase.Builder<WardrobeDatabase>): WardrobeDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()

class RoomWardrobeRepository(private val database: WardrobeDatabase) : WardrobeRepository {
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    override val items = database.clothing().observe().map { rows -> rows.map { json.decodeFromString<ClothingItem>(it.payload) } }
    override suspend fun save(item: ClothingItem) = database.clothing().save(ClothingEntity(item.id, json.encodeToString(item)))
    override suspend fun delete(id: String) = database.clothing().delete(id)
}

class RoomCityStorage(private val database: WardrobeDatabase) : CityStorage {
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    override suspend fun load(): City? = database.cities().load()?.let { json.decodeFromString<City>(it.payload) }
    override suspend fun save(city: City) = database.cities().save(CityEntity(payload = json.encodeToString(city)))
}
