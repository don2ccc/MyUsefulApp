package com.example.ai

import com.example.data.CarServiceCategory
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
