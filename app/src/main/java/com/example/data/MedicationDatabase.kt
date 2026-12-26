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
interface MedicationDao {
  @Query("SELECT * FROM med_profiles ORDER BY createdAtMillis ASC")
  fun observeProfiles(): Flow<List<MedicationProfileEntity>>

  @Query("SELECT * FROM med_profiles WHERE id = :profileId LIMIT 1")
  suspend fun getProfileById(profileId: Long): MedicationProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertProfile(profile: MedicationProfileEntity): Long

  @Update
  suspend fun updateProfile(profile: MedicationProfileEntity)

  @Query("DELETE FROM med_profiles WHERE id = :profileId")
  suspend fun deleteProfileById(profileId: Long)

  @Query("SELECT * FROM med_plans ORDER BY createdAtMillis ASC")
  fun observeAllPlans(): Flow<List<MedicationPlanEntity>>

  @Query("SELECT * FROM med_plans WHERE isEnabled = 1")
  suspend fun getEnabledPlans(): List<MedicationPlanEntity>

  @Query("SELECT * FROM med_plans WHERE id = :planId LIMIT 1")
  suspend fun getPlanById(planId: Long): MedicationPlanEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlan(plan: MedicationPlanEntity): Long

  @Update
  suspend fun updatePlan(plan: MedicationPlanEntity)

  @Query("UPDATE med_plans SET isEnabled = :enabled WHERE id = :planId")
  suspend fun setPlanEnabled(planId: Long, enabled: Boolean)

  @Query("UPDATE med_plans SET remainingStock = :stock WHERE id = :planId")
  suspend fun updatePlanStock(planId: Long, stock: Int?)

  @Query("DELETE FROM med_plans WHERE id = :planId")
  suspend fun deletePlanById(planId: Long)

  @Query("SELECT * FROM med_intake_logs ORDER BY takenAtMillis DESC, id DESC")
  fun observeAllLogs(): Flow<List<MedicationIntakeLogEntity>>

  @Query("SELECT * FROM med_intake_logs WHERE planId = :planId AND dateKey = :dateKey AND scheduledTimeText = :scheduledTime LIMIT 1")
  suspend fun getLogForDose(planId: Long, dateKey: String, scheduledTime: String): MedicationIntakeLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: MedicationIntakeLogEntity): Long

  @Query("DELETE FROM med_intake_logs WHERE id = :logId")
  suspend fun deleteLogById(logId: Long)
}

@Database(
  entities = [
    MedicationProfileEntity::class,
    MedicationPlanEntity::class,
    MedicationIntakeLogEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class MedicationDatabase : RoomDatabase() {
  abstract fun medicationDao(): MedicationDao

  companion object {
    @Volatile
    private var INSTANCE: MedicationDatabase? = null

    fun getInstance(context: Context): MedicationDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MedicationDatabase::class.java,
          "marmot_medication.db",
        ).build().also { INSTANCE = it }
      }
  }
}

class MedicationRepository(private val dao: MedicationDao) {
  val profilesFlow: Flow<List<MedicationProfileEntity>> = dao.observeProfiles()
  val allPlansFlow: Flow<List<MedicationPlanEntity>> = dao.observeAllPlans()
  val allLogsFlow: Flow<List<MedicationIntakeLogEntity>> = dao.observeAllLogs()

  suspend fun saveProfile(profile: MedicationProfileEntity): Long =
    if (profile.id == 0L) {
      dao.insertProfile(profile)
    } else {
      dao.updateProfile(profile)
      profile.id
    }

  suspend fun deleteProfile(profileId: Long) = dao.deleteProfileById(profileId)

  suspend fun savePlan(plan: MedicationPlanEntity): Long =
    if (plan.id == 0L) {
      dao.insertPlan(plan)
    } else {
      dao.updatePlan(plan)
      plan.id
    }

  suspend fun getEnabledPlans(): List<MedicationPlanEntity> = dao.getEnabledPlans()

  suspend fun getPlanById(planId: Long): MedicationPlanEntity? = dao.getPlanById(planId)

  suspend fun getProfileById(profileId: Long): MedicationProfileEntity? = dao.getProfileById(profileId)

  suspend fun setPlanEnabled(planId: Long, enabled: Boolean) = dao.setPlanEnabled(planId, enabled)

  suspend fun updatePlanStock(planId: Long, stock: Int?) = dao.updatePlanStock(planId, stock?.coerceAtLeast(0))

  suspend fun deletePlan(planId: Long) = dao.deletePlanById(planId)

  /**
   * Records or updates an intake event for a scheduled dose and keeps optional stock in sync.
   */
  suspend fun recordDose(
    plan: MedicationPlanEntity,
    dateKey: String,
    scheduledTimeText: String,
    status: MedicationIntakeStatus,
    note: String = "",
    takenAtMillis: Long = System.currentTimeMillis(),
  ): Long {
    val existing = dao.getLogForDose(plan.id, dateKey, scheduledTimeText)
    val prevStatus = existing?.status

    val entry =
      MedicationIntakeLogEntity(
        id = existing?.id ?: 0L,
        profileId = plan.profileId,
        planId = plan.id,
        planNameSnapshot = plan.name,
        dosageSnapshot = plan.dosageText,
        dateKey = dateKey,
        scheduledTimeText = scheduledTimeText,
        statusName = status.name,
        takenAtMillis = takenAtMillis,
        note = note.ifBlank { existing?.note.orEmpty() },
      )
    val savedId = dao.insertLog(entry)

    // Adjust remaining stock cleanly when status transitions into/out of TAKEN
    val stock = plan.remainingStock
    if (stock != null) {
      val nextStock =
        when {
          prevStatus != MedicationIntakeStatus.TAKEN && status == MedicationIntakeStatus.TAKEN ->
            (stock - 1).coerceAtLeast(0)
          prevStatus == MedicationIntakeStatus.TAKEN && status != MedicationIntakeStatus.TAKEN ->
            stock + 1
          else -> stock
        }
      if (nextStock != stock) {
        dao.updatePlanStock(plan.id, nextStock)
      }
    }
    return savedId
  }

  suspend fun undoDoseLog(log: MedicationIntakeLogEntity) {
    dao.deleteLogById(log.id)
    if (log.status == MedicationIntakeStatus.TAKEN) {
      val plan = dao.getPlanById(log.planId)
      if (plan?.remainingStock != null) {
        dao.updatePlanStock(plan.id, plan.remainingStock + 1)
      }
    }
  }

  suspend fun deleteLog(logId: Long) = dao.deleteLogById(logId)
}
