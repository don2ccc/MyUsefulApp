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

  @Query("DELETE FROM car_vehicles WHERE id = :vehicleId")
  suspend fun deleteVehicleById(vehicleId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: CarMaintenanceLogEntity): Long

  @Query("DELETE FROM car_maintenance_logs WHERE id = :logId")
  suspend fun deleteLogById(logId: Long)
}

@Database(
  entities = [VehicleEntity::class, CarMaintenanceLogEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class CarCareDatabase : RoomDatabase() {
  abstract fun carCareDao(): CarCareDao

  companion object {
    @Volatile
    private var INSTANCE: CarCareDatabase? = null

    fun getInstance(context: Context): CarCareDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          CarCareDatabase::class.java,
          "pocketpod_car_care.db",
        ).build().also { INSTANCE = it }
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
