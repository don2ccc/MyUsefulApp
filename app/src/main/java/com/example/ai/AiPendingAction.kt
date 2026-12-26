package com.example.ai

import com.example.data.CarServiceCategory
import com.example.data.CareCategory
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationMealTiming
import com.example.viewmodel.PodScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AiDraftStatus {
  PENDING,
  CONFIRMED,
  CANCELLED,
}

sealed interface AiDraftPayload {
  val title: String
  val moduleLabel: String
  val targetScreen: PodScreen

  data class CarMaintenanceLog(
    val vehicleId: Long,
    val vehicleName: String,
    val categoryName: String,
    val itemTitle: String,
    val costYuan: Double,
    val odometerKm: Int,
    val dateMillis: Long,
    val dateText: String,
    val locationShop: String,
    val notes: String,
    val nextDueIntervalKm: Int?,
    val nextDueMonths: Int?,
  ) : AiDraftPayload {
    override val title: String get() = "记一笔维保记录"
    override val moduleLabel: String get() = "爱车养护"
    override val targetScreen: PodScreen get() = PodScreen.CAR_CARE
    val category: CarServiceCategory get() = CarServiceCategory.fromName(categoryName)
  }

  data class CarOdometerUpdate(
    val vehicleId: Long,
    val vehicleName: String,
    val previousKm: Int,
    val newOdometerKm: Int,
  ) : AiDraftPayload {
    override val title: String get() = "更新车辆当前里程"
    override val moduleLabel: String get() = "爱车养护"
    override val targetScreen: PodScreen get() = PodScreen.CAR_CARE
  }

  data class CarVehicle(
    val name: String,
    val plateNumber: String,
    val modelYear: String,
    val odometerKm: Int,
    val specsNote: String,
  ) : AiDraftPayload {
    override val title: String get() = "新增车辆档案"
    override val moduleLabel: String get() = "爱车养护"
    override val targetScreen: PodScreen get() = PodScreen.CAR_CARE
  }

  data class LocationWaypoint(
    val name: String,
    val category: String,
    val note: String,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val hasGpsFix: Boolean,
  ) : AiDraftPayload {
    override val title: String get() = "保存位置航点"
    override val moduleLabel: String get() = "户外助手"
    override val targetScreen: PodScreen get() = PodScreen.OUTDOOR_LAB
  }

  data class WorkoutPlan(
    val name: String,
    val workSeconds: Int,
    val restSeconds: Int,
    val totalRounds: Int,
  ) : AiDraftPayload {
    override val title: String get() = "保存自定义训练计划"
    override val moduleLabel: String get() = "锻炼助手"
    override val targetScreen: PodScreen get() = PodScreen.PRODUCTIVITY
  }

  data class LifeProgressConfigDraft(
    val birthYear: Int,
    val birthMonth: Int,
    val birthDay: Int,
    val expectedLifespanYears: Int,
    val pinOnHome: Boolean? = null,
  ) : AiDraftPayload {
    override val title: String get() = "更新人生进度设置"
    override val moduleLabel: String get() = "人生进度"
    override val targetScreen: PodScreen get() = PodScreen.LIFE_PROGRESS
  }

  data class HomeMottoDraft(
    val previousMotto: String,
    val newMotto: String,
  ) : AiDraftPayload {
    override val title: String get() = "更新主页欢迎语"
    override val moduleLabel: String get() = "主页设置"
    override val targetScreen: PodScreen get() = PodScreen.MAIN_MENU
  }

  data class MedicationProfileDraft(
    val name: String,
    val relation: String,
    val conditions: String,
    val allergyNote: String,
    val doctorNote: String,
  ) : AiDraftPayload {
    override val title: String get() = "新建用药健康档案"
    override val moduleLabel: String get() = "健康助手 · 用药守护"
    override val targetScreen: PodScreen get() = PodScreen.MEDICATION_CARE
  }

  data class MedicationPlanDraft(
    val profileId: Long,
    val profileName: String,
    val name: String,
    val dosageText: String,
    val conditionTag: String,
    val mealTimingName: String,
    val timesCsv: String,
    val daysOfWeekCsv: String,
    val remainingStock: Int?,
    val notes: String,
  ) : AiDraftPayload {
    override val title: String get() = "添加用药提醒计划"
    override val moduleLabel: String get() = "健康助手 · 用药守护"
    override val targetScreen: PodScreen get() = PodScreen.MEDICATION_CARE
    val mealTiming: MedicationMealTiming get() = MedicationMealTiming.fromName(mealTimingName)
  }

  data class MedicationIntakeDraft(
    val profileId: Long,
    val profileName: String,
    val planId: Long,
    val planName: String,
    val dosageText: String,
    val dateKey: String,
    val scheduledTimeText: String,
    val statusName: String,
  ) : AiDraftPayload {
    override val title: String get() = "记录服药打卡"
    override val moduleLabel: String get() = "健康助手 · 用药守护"
    override val targetScreen: PodScreen get() = PodScreen.MEDICATION_CARE
    val status: MedicationIntakeStatus get() = MedicationIntakeStatus.fromName(statusName)
  }

  data class MedicationRestockDraft(
    val profileId: Long,
    val profileName: String,
    val planId: Long,
    val planName: String,
    val currentStock: Int?,
    val addDelta: Int,
  ) : AiDraftPayload {
    override val title: String get() = "补充余药库存"
    override val moduleLabel: String get() = "健康助手 · 用药守护"
    override val targetScreen: PodScreen get() = PodScreen.MEDICATION_CARE
  }

  data class CareItemDraft(
    val titleText: String,
    val personName: String,
    val categoryName: String,
    val intervalDays: Int,
    val reminderTimeText: String,
    val notes: String,
    val startToday: Boolean,
  ) : AiDraftPayload {
    override val title: String get() = "新建爱心关爱提醒"
    override val moduleLabel: String get() = "健康助手 · 爱心关爱"
    override val targetScreen: PodScreen get() = PodScreen.MEDICATION_CARE
    val category: CareCategory get() = CareCategory.fromName(categoryName)
  }

  data class CareCheckInDraft(
    val itemId: Long,
    val itemTitle: String,
    val personName: String,
    val intervalDays: Int,
    val note: String,
  ) : AiDraftPayload {
    override val title: String get() = "记录爱心关爱打卡"
    override val moduleLabel: String get() = "健康助手 · 爱心关爱"
    override val targetScreen: PodScreen get() = PodScreen.MEDICATION_CARE
  }

  data class DeviceSettingsDraft(
    val shellFinishName: String?,
    val wheelClickSound: Boolean?,
    val hapticsEnabled: Boolean?,
    val a4ReferenceHz: Int?,
  ) : AiDraftPayload {
    override val title: String get() = "更新机身设置"
    override val moduleLabel: String get() = "机身设置"
    override val targetScreen: PodScreen get() = PodScreen.SETTINGS
  }

  data class PantryItemDraftEntry(
    val name: String,
    val categoryName: String,
    val storageZoneName: String,
    val quantity: Double,
    val unit: String,
    val shelfLifeDays: Int,
    val notes: String = "",
    val catalogKey: String? = null,
    val caloriesPer100g: Int? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val nutritionTag: String = "",
  )

  data class PantryBatchDraft(
    val items: List<PantryItemDraftEntry>,
  ) : AiDraftPayload {
    override val title: String get() = if (items.size <= 1) "放入食材到家庭食库" else "批量放入 ${items.size} 种食材"
    override val moduleLabel: String get() = "家庭食库 · 冰箱库存"
    override val targetScreen: PodScreen get() = PodScreen.PANTRY_CARE
  }

  data class PantryConsumeEntry(
    val itemId: Long,
    val name: String,
    val unit: String,
    val currentQuantity: Double,
    val consumeDelta: Double,
    val removeAll: Boolean,
  ) {
    val remainingAfter: Double get() = if (removeAll) 0.0 else (currentQuantity - consumeDelta).coerceAtLeast(0.0)
  }

  data class PantryConsumeDraft(
    val items: List<PantryConsumeEntry>,
  ) : AiDraftPayload {
    override val title: String get() = if (items.size <= 1) "消耗/移除食材" else "批量消耗 ${items.size} 种食材"
    override val moduleLabel: String get() = "家庭食库 · 冰箱库存"
    override val targetScreen: PodScreen get() = PodScreen.PANTRY_CARE
  }

  data class FamilyRecipeDraft(
    val dishTitle: String,
    val categoryName: String,
    val ingredientsText: String,
    val stepsText: String,
    val cookMinutes: Int,
    val servings: Int,
    val rating: Int,
    val tipsNote: String,
    val isFavorite: Boolean = false,
  ) : AiDraftPayload {
    override val title: String get() = "收入家庭菜谱本"
    override val moduleLabel: String get() = "家庭食库 · 家庭菜谱"
    override val targetScreen: PodScreen get() = PodScreen.PANTRY_CARE
  }
}

data class AiPendingAction(
  val id: String = UUID.randomUUID().toString(),
  val payload: AiDraftPayload,
  val status: AiDraftStatus = AiDraftStatus.PENDING,
  val resultNote: String? = null,
)

object AiDraftFormatters {
  fun todayDateText(nowMillis: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

  fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

  fun parseDateOrDefault(raw: String?, defaultMillis: Long = System.currentTimeMillis()): Pair<Long, String> {
    val clean = raw?.trim().orEmpty()
    if (clean.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
      val parsed =
        runCatching {
          SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(clean)?.time
        }.getOrNull()
      if (parsed != null) {
        return parsed to clean
      }
    }
    return defaultMillis to formatDate(defaultMillis)
  }

  fun formatYuan(amount: Double): String {
    val safe = amount.coerceAtLeast(0.0)
    return if (safe % 1.0 == 0.0) {
      "¥${safe.toLong()}"
    } else {
      String.format(Locale.US, "¥%.2f", safe)
    }
  }
}
