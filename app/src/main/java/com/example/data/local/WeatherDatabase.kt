package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_cities")
data class SavedCityEntity(
    @PrimaryKey val merkezId: Int,
    val il: String,
    val ilce: String,
    val ilPlaka: Int,
    val sondurumIstNo: Int?,
    val saatlikIstNo: Int?,
    val gunlukIstNo: Int?,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Int?,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val merkezId: Int,
    val payloadJson: String,
    val fetchedAtMillis: Long
)

@Dao
interface WeatherDao {
    @Query("SELECT * FROM saved_cities ORDER BY addedAtMillis ASC")
    fun observeSavedCities(): Flow<List<SavedCityEntity>>

    @Query("SELECT * FROM saved_cities ORDER BY addedAtMillis ASC")
    suspend fun getSavedCitiesOnce(): List<SavedCityEntity>

    @Query("SELECT * FROM saved_cities WHERE merkezId = :merkezId LIMIT 1")
    suspend fun getCityById(merkezId: Int): SavedCityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCity(city: SavedCityEntity)

    @Query("DELETE FROM saved_cities WHERE merkezId = :merkezId")
    suspend fun deleteCity(merkezId: Int)

    @Query("SELECT * FROM weather_cache WHERE merkezId = :merkezId LIMIT 1")
    suspend fun getCache(merkezId: Int): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache")
    fun observeAllCaches(): Flow<List<WeatherCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCache(cache: WeatherCacheEntity)
}

@Database(
    entities = [SavedCityEntity::class, WeatherCacheEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WeatherDatabase : RoomDatabase() {
    abstract fun weatherDao(): WeatherDao

    companion object {
        @Volatile
        private var INSTANCE: WeatherDatabase? = null

        fun getInstance(context: Context): WeatherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WeatherDatabase::class.java,
                    "gokyuzu_weather.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
