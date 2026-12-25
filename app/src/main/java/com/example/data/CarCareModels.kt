package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class CarServiceCategory(
  val label: String,
  val shortLabel: String,
  val defaultKmInterval: Int?,
  val defaultMonthsInterval: Int?,
  val quickItems: List<String>,
) {
  OIL_FILTER(
    label = "机油机滤",
    shortLabel = "机油",
    defaultKmInterval = 8000,
    defaultMonthsInterval = 6,
    quickItems = listOf("全合成机油+机滤", "小保养常规检查", "半合成机油更换"),
  ),
  TIRES_BRAKES(
    label = "轮胎刹车",
    shortLabel = "胎刹",
    defaultKmInterval = 40000,
    defaultMonthsInterval = 36,
    quickItems = listOf("四轮换位+动平衡", "更换前刹车片", "更换后刹车片", "更换新轮胎", "四轮定位"),
  ),
  FILTERS(
    label = "空滤/空调滤",
    shortLabel = "滤芯",
    defaultKmInterval = 15000,
    defaultMonthsInterval = 12,
    quickItems = listOf("更换空调滤芯", "更换空气滤芯", "双滤芯套装更换"),
  ),
  FLUIDS(
    label = "油液/火花塞",
    shortLabel = "油液",
    defaultKmInterval = 40000,
    defaultMonthsInterval = 24,
    quickItems = listOf("更换刹车油", "更换防冻液", "更换变速箱油", "更换火花塞"),
  ),
  BATTERY_WIPER(
    label = "电瓶/雨刮",
    shortLabel = "易损",
    defaultKmInterval = 30000,
    defaultMonthsInterval = 24,
    quickItems = listOf("更换雨刮胶条", "更换蓄电池", "清洗节气门"),
  ),
  REPAIR(
    label = "故障维修",
    shortLabel = "维修",
    defaultKmInterval = null,
    defaultMonthsInterval = null,
    quickItems = listOf("补胎", "底盘异响检修", "漆面钣金修复", "更换传感器/配件"),
  ),
  INSPECTION_INSURANCE(
    label = "年检/保险",
    shortLabel = "年检",
    defaultKmInterval = null,
    defaultMonthsInterval = 12,
    quickItems = listOf("续交交强险+商业险", "上线年检", "申领免检电子标志"),
  );

  companion object {
    fun fromName(name: String): CarServiceCategory =
      entries.firstOrNull { it.name == name } ?: OIL_FILTER
  }
}

@Entity(tableName = "car_vehicles")
data class VehicleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val plateNumber: String = "",
  val modelYear: String = "",
  val currentOdometerKm: Int = 0,
  val specsNote: String = "",
  val photoPath: String? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "car_maintenance_logs",
  foreignKeys = [
    ForeignKey(
      entity = VehicleEntity::class,
      parentColumns = ["id"],
      childColumns = ["vehicleId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("vehicleId"), Index("serviceDateMillis")],
)
data class CarMaintenanceLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val vehicleId: Long,
  val categoryName: String,
  val title: String,
  val odometerKm: Int,
  val serviceDateMillis: Long,
  val locationShop: String = "",
  val costYuan: Double = 0.0,
  val notes: String = "",
  val nextDueIntervalKm: Int? = null,
  val nextDueMonths: Int? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val category: CarServiceCategory
    get() = CarServiceCategory.fromName(categoryName)
}

enum class CarDueSeverity {
  GOOD,
  DUE_SOON,
  OVERDUE,
}

data class CarDueAssessment(
  val category: CarServiceCategory,
  val latestLog: CarMaintenanceLogEntity,
  val nextDueKm: Int?,
  val remainingKm: Int?,
  val nextDueDateMillis: Long?,
  val remainingDays: Int?,
  val progressFraction: Float,
  val severity: CarDueSeverity,
)

data class CarExpenseSummary(
  val totalSpendYuan: Double,
  val recordCount: Int,
  val trackedKmSpan: Int,
  val costPerKmYuan: Double?,
  val spendByCategory: List<Pair<CarServiceCategory, Double>>,
)

object CarCareAdvisor {
  private const val MILLIS_PER_DAY = 86_400_000L
  private const val DAYS_PER_MONTH = 30.4375

  fun assessDueItems(
    vehicle: VehicleEntity,
    logs: List<CarMaintenanceLogEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<CarDueAssessment> {
    val latestByCategory =
      logs
        .filter { it.vehicleId == vehicle.id }
        .sortedWith(compareByDescending<CarMaintenanceLogEntity> { it.serviceDateMillis }.thenByDescending { it.odometerKm })
        .groupBy { it.category }

    return latestByCategory.values.mapNotNull { categoryLogs ->
      val latest = categoryLogs.firstOrNull() ?: return@mapNotNull null
      val kmInterval = latest.nextDueIntervalKm?.takeIf { it > 0 }
      val monthsInterval = latest.nextDueMonths?.takeIf { it > 0 }
      if (kmInterval == null && monthsInterval == null) return@mapNotNull null

      val nextDueKm = kmInterval?.let { latest.odometerKm + it }
      val remainingKm = nextDueKm?.let { it - vehicle.currentOdometerKm }
      val kmProgress =
        kmInterval?.let { interval ->
          ((vehicle.currentOdometerKm - latest.odometerKm).coerceAtLeast(0).toFloat() / interval.toFloat())
        }

      val nextDueDateMillis =
        monthsInterval?.let { months ->
          latest.serviceDateMillis + (months * DAYS_PER_MONTH * MILLIS_PER_DAY).roundToLong()
        }
      val remainingDays =
        nextDueDateMillis?.let { dueAt ->
          ((dueAt - nowMillis).toDouble() / MILLIS_PER_DAY.toDouble()).roundToInt()
        }
      val timeProgress =
        nextDueDateMillis?.let { dueAt ->
          val span = (dueAt - latest.serviceDateMillis).coerceAtLeast(1L)
          ((nowMillis - latest.serviceDateMillis).coerceAtLeast(0L).toFloat() / span.toFloat())
        }

      val severity =
        when {
          (remainingKm != null && remainingKm <= 0) || (remainingDays != null && remainingDays <= 0) ->
            CarDueSeverity.OVERDUE
          (remainingKm != null && remainingKm <= 1000) || (remainingDays != null && remainingDays <= 30) ->
            CarDueSeverity.DUE_SOON
          else -> CarDueSeverity.GOOD
        }

      val progress = listOfNotNull(kmProgress, timeProgress).maxOrNull()?.coerceIn(0f, 1f) ?: 0f

      CarDueAssessment(
        category = latest.category,
        latestLog = latest,
        nextDueKm = nextDueKm,
        remainingKm = remainingKm,
        nextDueDateMillis = nextDueDateMillis,
        remainingDays = remainingDays,
        progressFraction = progress,
        severity = severity,
      )
    }.sortedWith(
      compareBy<CarDueAssessment> {
        when (it.severity) {
          CarDueSeverity.OVERDUE -> 0
          CarDueSeverity.DUE_SOON -> 1
          CarDueSeverity.GOOD -> 2
        }
      }.thenByDescending { it.progressFraction }
    )
  }

  fun summarizeExpenses(
    vehicle: VehicleEntity,
    logs: List<CarMaintenanceLogEntity>,
  ): CarExpenseSummary {
    val vehicleLogs = logs.filter { it.vehicleId == vehicle.id }
    val totalSpend = vehicleLogs.sumOf { it.costYuan.coerceAtLeast(0.0) }
    val minKm = vehicleLogs.minOfOrNull { it.odometerKm }
    val maxKm = maxOf(vehicle.currentOdometerKm, vehicleLogs.maxOfOrNull { it.odometerKm } ?: 0)
    val kmSpan = if (minKm != null && maxKm > minKm) maxKm - minKm else 0
    val perKm = if (kmSpan >= 100 && totalSpend > 0.0) totalSpend / kmSpan else null

    val byCategory =
      vehicleLogs
        .groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.costYuan.coerceAtLeast(0.0) } }
        .filterValues { it > 0.0 }
        .entries
        .sortedByDescending { it.value }
        .map { it.key to it.value }

    return CarExpenseSummary(
      totalSpendYuan = totalSpend,
      recordCount = vehicleLogs.size,
      trackedKmSpan = kmSpan,
      costPerKmYuan = perKm,
      spendByCategory = byCategory,
    )
  }

  fun recentShopSuggestions(logs: List<CarMaintenanceLogEntity>): List<String> =
    logs.asSequence()
      .map { it.locationShop.trim() }
      .filter { it.isNotEmpty() }
      .distinct()
      .take(6)
      .toList()
}
