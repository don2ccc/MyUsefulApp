package com.example.data

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class WorkoutPlan(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val workSeconds: Int,
  val restSeconds: Int,
  val totalRounds: Int,
  val isCustom: Boolean = true,
) {
  fun toJsonObject(): JSONObject =
    JSONObject().apply {
      put("id", id)
      put("name", name)
      put("workSeconds", workSeconds)
      put("restSeconds", restSeconds)
      put("totalRounds", totalRounds)
      put("isCustom", isCustom)
    }

  companion object {
    fun fromJsonObject(json: JSONObject): WorkoutPlan =
      WorkoutPlan(
        id = json.optString("id", UUID.randomUUID().toString()),
        name = json.optString("name", "自定义训练"),
        workSeconds = json.optInt("workSeconds", 45),
        restSeconds = json.optInt("restSeconds", 15),
        totalRounds = json.optInt("totalRounds", 6),
        isCustom = json.optBoolean("isCustom", true),
      )

    val BUILT_IN_PLANS =
      listOf(
        WorkoutPlan("builtin_hiit", "HIIT 45/15", 45, 15, 6, isCustom = false),
        WorkoutPlan("builtin_tabata", "Tabata 20/10", 20, 10, 8, isCustom = false),
        WorkoutPlan("builtin_rest90", "组间休息 90s", 60, 90, 5, isCustom = false),
      )
  }
}

data class WorkoutRecord(
  val id: String = UUID.randomUUID().toString(),
  val timestamp: Long = System.currentTimeMillis(),
  val planName: String,
  val workSeconds: Int,
  val restSeconds: Int,
  val totalRounds: Int,
  val totalElapsedSeconds: Int,
) {
  fun formattedDate(): String {
    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
  }

  fun formattedElapsed(): String {
    val m = totalElapsedSeconds / 60
    val s = totalElapsedSeconds % 60
    return if (m > 0) "${m}分${s}秒" else "${s}秒"
  }

  fun toJsonObject(): JSONObject =
    JSONObject().apply {
      put("id", id)
      put("timestamp", timestamp)
      put("planName", planName)
      put("workSeconds", workSeconds)
      put("restSeconds", restSeconds)
      put("totalRounds", totalRounds)
      put("totalElapsedSeconds", totalElapsedSeconds)
    }

  companion object {
    fun fromJsonObject(json: JSONObject): WorkoutRecord =
      WorkoutRecord(
        id = json.optString("id", UUID.randomUUID().toString()),
        timestamp = json.optLong("timestamp", System.currentTimeMillis()),
        planName = json.optString("planName", "训练计划"),
        workSeconds = json.optInt("workSeconds", 45),
        restSeconds = json.optInt("restSeconds", 15),
        totalRounds = json.optInt("totalRounds", 6),
        totalElapsedSeconds = json.optInt("totalElapsedSeconds", 0),
      )
  }
}
