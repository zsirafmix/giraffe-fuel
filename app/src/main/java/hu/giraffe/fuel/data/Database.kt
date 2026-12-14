package hu.giraffe.fuel.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Vehicle>>

    @Insert suspend fun insert(vehicle: Vehicle): Long
    @Update suspend fun update(vehicle: Vehicle)
    @Delete suspend fun delete(vehicle: Vehicle)

    @Query("DELETE FROM vehicles WHERE isDemo = 1")
    suspend fun deleteDemo()
}

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel_entries WHERE vehicleId = :vehicleId ORDER BY timestamp ASC, id ASC")
    fun observeForVehicle(vehicleId: Long): Flow<List<FuelEntry>>

    @Query("SELECT * FROM fuel_entries ORDER BY timestamp ASC, id ASC")
    fun observeAll(): Flow<List<FuelEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FuelEntry): Long

    @Update suspend fun update(entry: FuelEntry)
    @Delete suspend fun delete(entry: FuelEntry)

    @Query("DELETE FROM fuel_entries")
    suspend fun deleteAll()
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM service_entries WHERE vehicleId = :vehicleId ORDER BY timestamp DESC, id DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<ServiceEntry>>

    @Insert suspend fun insert(entry: ServiceEntry): Long
    @Delete suspend fun delete(entry: ServiceEntry)

    @Query("DELETE FROM service_entries")
    suspend fun deleteAll()
}

@Database(
    entities = [Vehicle::class, FuelEntry::class, ServiceEntry::class],
    version = 1,
    exportSchema = true
)
abstract class FuelDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun fuelDao(): FuelDao
    abstract fun serviceDao(): ServiceDao

    companion object {
        @Volatile private var instance: FuelDatabase? = null

        fun get(context: Context): FuelDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, FuelDatabase::class.java, "giraffe-fuel.db"
                ).build().also { instance = it }
            }
    }
}
