package be.drivefree.app
import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Float,
    val averageSpeedKmh: Float,
    val maxSpeedKmh: Float,
    val routePoints: String = ""
)
@Dao
interface TripDao {
    @Insert suspend fun insert(trip: TripEntity)
    @Query("SELECT * FROM trips ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<TripEntity>>
}
@Database(entities = [TripEntity::class], version = 2, exportSchema = false)
abstract class DriveFreeDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN routePoints TEXT NOT NULL DEFAULT ''")
            }
        }
        @Volatile private var INSTANCE: DriveFreeDatabase? = null
        fun get(context: Context): DriveFreeDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, DriveFreeDatabase::class.java, "drivefree.db")
                    .addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
    }
}
