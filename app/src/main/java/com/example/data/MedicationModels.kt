package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MedicationMealTiming(val label: String, val shortLabel: String) {
  BEFORE_MEAL("饭前服用", "饭前"),
  AFTER_MEAL("饭后服用", "饭后"),
  WITH_MEAL("随餐服用", "随餐"),
  ANYTIME("不限餐时", "不限");

  companion object {
    fun fromName(name: String): MedicationMealTiming =
      entries.firstOrNull { it.name == name } ?: ANYTIME
  }
}

enum class MedicationIntakeStatus(val label: String) {
  TAKEN("已服用"),
  SKIPPED("已跳过");

  companion object {
    fun fromName(name: String): MedicationIntakeStatus =
      entries.firstOrNull { it.name == name } ?: TAKEN
  }
}

enum class DoseDisplayStatus(val label: String) {
  TAKEN("已服用"),
  SKIPPED("已跳过"),
  OVERDUE("已超时"),
  DUE_NOW("现在该吃"),
  UPCOMING("待服用"),
}

val CHRONIC_CONDITION_PRESETS =
  listOf("高血压", "糖尿病", "高血脂", "甲状腺", "心血管", "痛风", "胃部养护", "日常保健")

val COMMON_MED_TIME_PRESETS =
  listOf("07:00", "08:00", "12:00", "18:00", "20:00", "22:00")

@Entity(tableName = "med_profiles")
data class MedicationProfileEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val relation: String = "本人",
  val conditions: String = "",
  val allergyNote: String = "",
  val doctorNote: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val conditionList: List<String>
    get() =
      conditions.split(',', '，', '、')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

@Entity(
  tableName = "med_plans",
  foreignKeys = [
    ForeignKey(
      entity = MedicationProfileEntity::class,
      parentColumns = ["id"],
      childColumns = ["profileId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("profileId")],
)
data class MedicationPlanEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val profileId: Long,
  val name: String,
  val dosageText: String = "1 片",
  val conditionTag: String = "高血压",
  val mealTimingName: String = MedicationMealTiming.AFTER_MEAL.name,
  val timesCsv: String = "08:00",
  val daysOfWeekCsv: String = "1,2,3,4,5,6,7",
  val remainingStock: Int? = null,
  val notes: String = "",
  val isEnabled: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val mealTiming: MedicationMealTiming
    get() = MedicationMealTiming.fromName(mealTimingName)

  val reminderTimes: List<String>
    get() =
      timesCsv.split(',')
        .map { it.trim() }
        .filter { Regex("""^\d{2}:\d{2}$""").matches(it) }
        .distinct()
        .sorted()

  /** ISO weekday numbers: 1 = Monday .. 7 = Sunday. */
  val activeDays: Set<Int>
    get() =
      daysOfWeekCsv.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet()
        .ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
}

@Entity(
  tableName = "med_intake_logs",
  foreignKeys = [
    ForeignKey(
      entity = MedicationProfileEntity::class,
      parentColumns = ["id"],
      childColumns = ["profileId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = MedicationPlanEntity::class,
      parentColumns = ["id"],
      childColumns = ["planId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index("profileId"),
    Index("planId"),
    Index("dateKey"),
    Index(value = ["planId", "dateKey", "scheduledTimeText"], unique = true),
  ],
)
data class MedicationIntakeLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val profileId: Long,
  val planId: Long,
  val planNameSnapshot: String,
  val dosageSnapshot: String,
  val dateKey: String,
  val scheduledTimeText: String,
  val statusName: String = MedicationIntakeStatus.TAKEN.name,
  val takenAtMillis: Long = System.currentTimeMillis(),
  val note: String = "",
) {
  val status: MedicationIntakeStatus
    get() = MedicationIntakeStatus.fromName(statusName)
}
