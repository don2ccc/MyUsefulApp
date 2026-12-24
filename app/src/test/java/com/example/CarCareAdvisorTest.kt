package com.example

import com.example.data.CarCareAdvisor
import com.example.data.CarDueSeverity
import com.example.data.CarMaintenanceLogEntity
import com.example.data.CarServiceCategory
import com.example.data.VehicleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarCareAdvisorTest {

  private val vehicle =
    VehicleEntity(
      id = 1L,
      name = "雅阁混动",
      plateNumber = "京A12345",
      currentOdometerKm = 48500,
    )

  @Test
  fun overdueAndDueSoon_calculatedAccuratelyByOdometer() {
    val now = 1_700_000_000_000L
    val logs =
      listOf(
        // Oil changed at 40,000 with 8,000 km interval -> due at 48,000 -> 500 km overdue at 48,500
        CarMaintenanceLogEntity(
          id = 1L,
          vehicleId = 1L,
          categoryName = CarServiceCategory.OIL_FILTER.name,
          title = "全合成机油+机滤",
          odometerKm = 40000,
          serviceDateMillis = now - 30L * 86_400_000L,
          locationShop = "途虎养车",
          costYuan = 480.0,
          nextDueIntervalKm = 8000,
          nextDueMonths = 6,
        ),
        // Filters changed at 34,000 with 15,000 km interval -> due at 49,000 -> 500 km left (DUE_SOON)
        CarMaintenanceLogEntity(
          id = 2L,
          vehicleId = 1L,
          categoryName = CarServiceCategory.FILTERS.name,
          title = "更换空调滤芯",
          odometerKm = 34000,
          serviceDateMillis = now - 60L * 86_400_000L,
          locationShop = "4S店",
          costYuan = 120.0,
          nextDueIntervalKm = 15000,
          nextDueMonths = 12,
        ),
      )

    val assessments = CarCareAdvisor.assessDueItems(vehicle, logs, nowMillis = now)
    assertEquals(2, assessments.size)
    assertEquals(CarServiceCategory.OIL_FILTER, assessments[0].category)
    assertEquals(CarDueSeverity.OVERDUE, assessments[0].severity)
    assertEquals(-500, assessments[0].remainingKm)

    assertEquals(CarServiceCategory.FILTERS, assessments[1].category)
    assertEquals(CarDueSeverity.DUE_SOON, assessments[1].severity)
    assertEquals(500, assessments[1].remainingKm)
  }

  @Test
  fun expenseSummary_computesTotalAndPerKmCost() {
    val logs =
      listOf(
        CarMaintenanceLogEntity(
          id = 1L,
          vehicleId = 1L,
          categoryName = CarServiceCategory.OIL_FILTER.name,
          title = "机油",
          odometerKm = 40000,
          serviceDateMillis = 1_700_000_000_000L,
          locationShop = "途虎养车",
          costYuan = 500.0,
        ),
        CarMaintenanceLogEntity(
          id = 2L,
          vehicleId = 1L,
          categoryName = CarServiceCategory.TIRES_BRAKES.name,
          title = "换刹车片",
          odometerKm = 45000,
          serviceDateMillis = 1_705_000_000_000L,
          locationShop = "米其林驰加",
          costYuan = 1200.0,
        ),
      )

    val summary = CarCareAdvisor.summarizeExpenses(vehicle, logs)
    assertEquals(1700.0, summary.totalSpendYuan, 0.01)
    assertEquals(2, summary.recordCount)
    assertEquals(8500, summary.trackedKmSpan)
    assertNotNull(summary.costPerKmYuan)
    assertEquals(0.20, summary.costPerKmYuan!!, 0.001)
    assertEquals(CarServiceCategory.TIRES_BRAKES, summary.spendByCategory.first().first)
  }

  @Test
  fun recentShopSuggestions_deduplicatesAndIgnoresBlank() {
    val logs =
      listOf(
        CarMaintenanceLogEntity(1L, 1L, CarServiceCategory.OIL_FILTER.name, "A", 1000, 3L, "途虎养车"),
        CarMaintenanceLogEntity(2L, 1L, CarServiceCategory.REPAIR.name, "B", 1100, 2L, ""),
        CarMaintenanceLogEntity(3L, 1L, CarServiceCategory.FILTERS.name, "C", 1200, 1L, "途虎养车"),
        CarMaintenanceLogEntity(4L, 1L, CarServiceCategory.FLUIDS.name, "D", 1300, 0L, "本田4S店"),
      )
    val shops = CarCareAdvisor.recentShopSuggestions(logs)
    assertEquals(listOf("途虎养车", "本田4S店"), shops)
    assertNull(
      CarCareAdvisor.summarizeExpenses(vehicle.copy(currentOdometerKm = 40000), logs.take(1)).costPerKmYuan
    )
    assertTrue(CarCareAdvisor.assessDueItems(vehicle, emptyList()).isEmpty())
  }
}
