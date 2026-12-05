package be.drivefree.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Float,
    val averageSpeedKmh: Float,
    val maxSpeedKmh: Float
)

@Dao
interface TripDao {
    @Insert
    suspend fun insert(trip: TripEntity)

    @Query("SELECT * FROM trips ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<TripEntity>>
}

@Database(entities = [TripEntity::class], version = 1, exportSchema = false)
abstract class DriveFreeDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        @Volatile private var INSTANCE: DriveFreeDatabase? = null

        fun get(context: Context): DriveFreeDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DriveFreeDatabase::class.java,
                    "drivefree.db"
                ).build().also { INSTANCE = it }
            }
    }
}
