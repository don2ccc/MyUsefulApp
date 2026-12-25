package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface CarCareDao {
  @Query("SELECT * FROM car_vehicles ORDER BY createdAtMillis ASC")
  fun observeVehicles(): Flow<List<VehicleEntity>>

  @Query("SELECT * FROM car_maintenance_logs ORDER BY serviceDateMillis DESC, odometerKm DESC, id DESC")
  fun observeAllLogs(): Flow<List<CarMaintenanceLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVehicle(vehicle: VehicleEntity): Long

  @Update
  suspend fun updateVehicle(vehicle: VehicleEntity)

  @Query("UPDATE car_vehicles SET currentOdometerKm = :odometerKm WHERE id = :vehicleId")
  suspend fun updateVehicleOdometer(vehicleId: Long, odometerKm: Int)

  @Query("UPDATE car_vehicles SET photoPath = :photoPath WHERE id = :vehicleId")
  suspend fun updateVehiclePhoto(vehicleId: Long, photoPath: String?)

  @Query("DELETE FROM car_vehicles WHERE id = :vehicleId")
  suspend fun deleteVehicleById(vehicleId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: CarMaintenanceLogEntity): Long

  @Query("DELETE FROM car_maintenance_logs WHERE id = :logId")
  suspend fun deleteLogById(logId: Long)
}

@Database(
  entities = [VehicleEntity::class, CarMaintenanceLogEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class CarCareDatabase : RoomDatabase() {
  abstract fun carCareDao(): CarCareDao

  companion object {
    @Volatile
    private var INSTANCE: CarCareDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE car_vehicles ADD COLUMN photoPath TEXT")
        }
      }

    fun getInstance(context: Context): CarCareDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          CarCareDatabase::class.java,
          "pocketpod_car_care.db",
        ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
      }
  }
}

class CarCareRepository(private val dao: CarCareDao) {
  val vehiclesFlow: Flow<List<VehicleEntity>> = dao.observeVehicles()
  val allLogsFlow: Flow<List<CarMaintenanceLogEntity>> = dao.observeAllLogs()

  suspend fun saveVehicle(vehicle: VehicleEntity): Long {
    return if (vehicle.id == 0L) {
      dao.insertVehicle(vehicle)
    } else {
      dao.updateVehicle(vehicle)
      vehicle.id
    }
  }

  suspend fun updateVehicleOdometer(vehicleId: Long, odometerKm: Int) {
    dao.updateVehicleOdometer(vehicleId, odometerKm.coerceAtLeast(0))
  }

  suspend fun updateVehiclePhoto(vehicleId: Long, photoPath: String?) {
    dao.updateVehiclePhoto(vehicleId, photoPath)
  }

  suspend fun deleteVehicle(vehicleId: Long) {
    dao.deleteVehicleById(vehicleId)
  }

  suspend fun saveLog(log: CarMaintenanceLogEntity): Long {
    return dao.insertLog(log)
  }

  suspend fun deleteLog(logId: Long) {
    dao.deleteLogById(logId)
  }
}
