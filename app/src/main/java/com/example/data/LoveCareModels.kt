package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CareCategory(
  val label: String,
  val defaultIntervalDays: Int,
  val defaultTimeText: String,
) {
  ORTHODONTIC("牙齿矫正", 3, "20:00"),
  SKIN_WOUND("换药护理", 2, "19:00"),
  EYE_CARE("视力护理", 1, "21:00"),
  REHAB("康复训练", 2, "18:30"),
  GROWTH("成长记录", 30, "10:00"),
  OTHER("日常关爱", 3, "20:00");

  companion object {
    fun fromName(name: String): CareCategory =
      entries.firstOrNull { it.name == name } ?: OTHER
  }
}

data class CareQuickPreset(
  val title: String,
  val personHint: String,
  val category: CareCategory,
  val intervalDays: Int,
  val reminderTimeText: String,
  val noteHint: String,
)

val LOVE_CARE_PRESETS =
  listOf(
    CareQuickPreset(
      title = "牙齿矫正调节",
      personHint = "孩子",
      category = CareCategory.ORTHODONTIC,
      intervalDays = 3,
      reminderTimeText = "20:00",
      noteHint = "调节扩弓器/牙套，拍照留档对比变化",
    ),
    CareQuickPreset(
      title = "伤口换药观察",
      personHint = "家人",
      category = CareCategory.SKIN_WOUND,
      intervalDays = 2,
      reminderTimeText = "19:00",
      noteHint = "消毒更换敷料，拍照观察愈合情况",
    ),
    CareQuickPreset(
      title = "视力护理打卡",
      personHint = "孩子",
      category = CareCategory.EYE_CARE,
      intervalDays = 1,
      reminderTimeText = "21:00",
      noteHint = "按计划完成眼部护理并记录",
    ),
    CareQuickPreset(
      title = "生长变化留档",
      personHint = "孩子",
      category = CareCategory.GROWTH,
      intervalDays = 30,
      reminderTimeText = "10:00",
      noteHint = "定期拍照记录身高与阶段变化",
    ),
  )

@Entity(tableName = "care_items")
data class CareItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val personName: String = "孩子",
  val categoryName: String = CareCategory.ORTHODONTIC.name,
  val intervalDays: Int = 3,
  val reminderTimeText: String = "20:00",
  val lastDoneAtMillis: Long? = null,
  val nextDueAtMillis: Long = System.currentTimeMillis(),
  val notes: String = "",
  val isEnabled: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val category: CareCategory
    get() = CareCategory.fromName(categoryName)
}

@Entity(
  tableName = "care_records",
  foreignKeys = [
    ForeignKey(
      entity = CareItemEntity::class,
      parentColumns = ["id"],
      childColumns = ["itemId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("itemId"), Index("recordedAtMillis")],
)
data class CareRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val itemId: Long,
  val itemTitleSnapshot: String,
  val personSnapshot: String,
  val note: String = "",
  val photoPath: String? = null,
  val recordedAtMillis: Long = System.currentTimeMillis(),
)
