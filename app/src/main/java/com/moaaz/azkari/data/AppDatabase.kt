package com.moaaz.azkari.data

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

@Entity(tableName = "custom_azkar")
data class CustomZikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val text: String,
    val targetCount: Int = 1,
    val virtue: String = ""
)

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val tasbeehCount: Int = 0,
    val azkarCompletedCount: Int = 0,
    val morningDone: Boolean = false,
    val eveningDone: Boolean = false,
    val sleepDone: Boolean = false,
    val witrDone: Boolean = false,
    val quranDone: Boolean = false
)

@Dao
interface CustomZikrDao {
    @Query("SELECT * FROM custom_azkar ORDER BY id DESC")
    fun observeAll(): Flow<List<CustomZikrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CustomZikrEntity)

    @Query("DELETE FROM custom_azkar WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DailyStatDao {
    @Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey")
    fun observeByDate(dateKey: String): Flow<DailyStatEntity?>

    @Query("SELECT * FROM daily_stats ORDER BY dateKey DESC LIMIT 30")
    fun observeRecent(): Flow<List<DailyStatEntity>>

    @Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey")
    suspend fun getByDate(dateKey: String): DailyStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: DailyStatEntity)
}

@Database(
    entities = [CustomZikrEntity::class, DailyStatEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customZikrDao(): CustomZikrDao
    abstract fun dailyStatDao(): DailyStatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "azkari_personal.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
