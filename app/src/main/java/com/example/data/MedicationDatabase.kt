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

  // --- Love Care Items & Photo Records ---

  @Query("SELECT * FROM care_items ORDER BY nextDueAtMillis ASC, createdAtMillis ASC")
  fun observeCareItems(): Flow<List<CareItemEntity>>

  @Query("SELECT * FROM care_items WHERE isEnabled = 1")
  suspend fun getEnabledCareItems(): List<CareItemEntity>

  @Query("SELECT * FROM care_items WHERE id = :itemId LIMIT 1")
  suspend fun getCareItemById(itemId: Long): CareItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCareItem(item: CareItemEntity): Long

  @Update
  suspend fun updateCareItem(item: CareItemEntity)

  @Query("UPDATE care_items SET isEnabled = :enabled WHERE id = :itemId")
  suspend fun setCareItemEnabled(itemId: Long, enabled: Boolean)

  @Query("UPDATE care_items SET lastDoneAtMillis = :lastDoneMillis, nextDueAtMillis = :nextDueMillis WHERE id = :itemId")
  suspend fun updateCareItemSchedule(itemId: Long, lastDoneMillis: Long, nextDueMillis: Long)

  @Query("DELETE FROM care_items WHERE id = :itemId")
  suspend fun deleteCareItemById(itemId: Long)

  @Query("SELECT * FROM care_records ORDER BY recordedAtMillis DESC, id DESC")
  fun observeCareRecords(): Flow<List<CareRecordEntity>>

  @Query("SELECT photoPath FROM care_records WHERE itemId = :itemId AND photoPath IS NOT NULL")
  suspend fun getCarePhotoPathsForItem(itemId: Long): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCareRecord(record: CareRecordEntity): Long

  @Query("DELETE FROM care_records WHERE id = :recordId")
  suspend fun deleteCareRecordById(recordId: Long)
}

@Database(
  entities = [
    MedicationProfileEntity::class,
    MedicationPlanEntity::class,
    MedicationIntakeLogEntity::class,
    CareItemEntity::class,
    CareRecordEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class MedicationDatabase : RoomDatabase() {
  abstract fun medicationDao(): MedicationDao

  companion object {
    @Volatile
    private var INSTANCE: MedicationDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `care_items` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `title` TEXT NOT NULL,
              `personName` TEXT NOT NULL,
              `categoryName` TEXT NOT NULL,
              `intervalDays` INTEGER NOT NULL,
              `reminderTimeText` TEXT NOT NULL,
              `lastDoneAtMillis` INTEGER,
              `nextDueAtMillis` INTEGER NOT NULL,
              `notes` TEXT NOT NULL,
              `isEnabled` INTEGER NOT NULL,
              `createdAtMillis` INTEGER NOT NULL
            )
            """.trimIndent(),
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `care_records` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `itemId` INTEGER NOT NULL,
              `itemTitleSnapshot` TEXT NOT NULL,
              `personSnapshot` TEXT NOT NULL,
              `note` TEXT NOT NULL,
              `photoPath` TEXT,
              `recordedAtMillis` INTEGER NOT NULL,
              FOREIGN KEY(`itemId`) REFERENCES `care_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_records_itemId` ON `care_records` (`itemId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_records_recordedAtMillis` ON `care_records` (`recordedAtMillis`)")
        }
      }

    fun getInstance(context: Context): MedicationDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MedicationDatabase::class.java,
          "marmot_medication.db",
        ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
      }
  }
}

class MedicationRepository(private val dao: MedicationDao) {
  val profilesFlow: Flow<List<MedicationProfileEntity>> = dao.observeProfiles()
  val allPlansFlow: Flow<List<MedicationPlanEntity>> = dao.observeAllPlans()
  val allLogsFlow: Flow<List<MedicationIntakeLogEntity>> = dao.observeAllLogs()
  val careItemsFlow: Flow<List<CareItemEntity>> = dao.observeCareItems()
  val careRecordsFlow: Flow<List<CareRecordEntity>> = dao.observeCareRecords()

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

  // --- Love Care Repository Helpers ---

  suspend fun getEnabledCareItems(): List<CareItemEntity> = dao.getEnabledCareItems()

  suspend fun getCareItemById(itemId: Long): CareItemEntity? = dao.getCareItemById(itemId)

  suspend fun saveCareItem(item: CareItemEntity): Long =
    if (item.id == 0L) {
      dao.insertCareItem(item)
    } else {
      dao.updateCareItem(item)
      item.id
    }

  suspend fun setCareItemEnabled(itemId: Long, enabled: Boolean) = dao.setCareItemEnabled(itemId, enabled)

  suspend fun getCarePhotoPathsForItem(itemId: Long): List<String> = dao.getCarePhotoPathsForItem(itemId)

  suspend fun deleteCareItem(itemId: Long) = dao.deleteCareItemById(itemId)

  suspend fun recordCareCheckIn(
    item: CareItemEntity,
    note: String,
    photoPath: String?,
    recordedAtMillis: Long = System.currentTimeMillis(),
  ): Pair<Long, Long> {
    val record =
      CareRecordEntity(
        itemId = item.id,
        itemTitleSnapshot = item.title,
        personSnapshot = item.personName,
        note = note.trim(),
        photoPath = photoPath,
        recordedAtMillis = recordedAtMillis,
      )
    val recordId = dao.insertCareRecord(record)
    val nextDue =
      LoveCareMath.computeNextDueMillis(
        intervalDays = item.intervalDays,
        reminderTimeText = item.reminderTimeText,
        fromMillis = recordedAtMillis,
      )
    dao.updateCareItemSchedule(item.id, recordedAtMillis, nextDue)
    return recordId to nextDue
  }

  suspend fun deleteCareRecord(recordId: Long) = dao.deleteCareRecordById(recordId)
}
