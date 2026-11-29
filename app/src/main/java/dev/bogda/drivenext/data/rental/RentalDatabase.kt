package dev.bogda.drivenext.data.rental

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.bogda.drivenext.data.cars.Car
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites", primaryKeys = ["owner", "car_id"])
data class FavoriteCar(
    val owner: String,
    @Embedded(prefix = "car_") val car: Car
)

@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val owner: String,
    @Embedded(prefix = "car_") val car: Car,
    val startAt: Long,
    val endAt: Long,
    val driver: String,
    val license: String,
    val days: Int,
    val rent: Long,
    val insurance: Long,
    val cancelledAt: Long? = null
) {
    val total: Long get() = rent + insurance
}

@Dao
interface RentalDao {
    @Query("SELECT * FROM favorites WHERE owner = :owner ORDER BY car_brand, car_model")
    fun favorites(owner: String): Flow<List<FavoriteCar>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE owner = :owner AND car_id = :id)")
    suspend fun isFavorite(owner: String, id: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteCar)

    @Query("DELETE FROM favorites WHERE owner = :owner AND car_id = :id")
    suspend fun removeFavorite(owner: String, id: Int)

    @Query("SELECT * FROM bookings WHERE owner = :owner ORDER BY startAt DESC")
    fun bookings(owner: String): Flow<List<Booking>>

    @Query("SELECT * FROM bookings WHERE owner = :owner AND id = :id")
    fun booking(owner: String, id: Long): Flow<Booking?>

    @Insert
    suspend fun addBooking(booking: Booking): Long

    @Query("UPDATE bookings SET cancelledAt = :now WHERE owner = :owner AND id = :id AND cancelledAt IS NULL AND endAt > :now")
    suspend fun cancelBooking(owner: String, id: Long, now: Long): Int
}

@Database(entities = [FavoriteCar::class, Booking::class], version = 1, exportSchema = false)
abstract class RentalDatabase : RoomDatabase() {
    abstract fun rentals(): RentalDao

    companion object {
        @Volatile
        private var instance: RentalDatabase? = null

        fun getInstance(context: Context): RentalDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                RentalDatabase::class.java,
                "drivenext_rentals"
            ).build().also { instance = it }
        }
    }
}
