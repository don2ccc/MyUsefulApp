package com.example.data

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LocationWaypointRecord(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val category: String, // e.g. "钓鱼 🎣", "露营 ⛺", "美景 🌄", "停车 🅿️", "美食 ☕", "笔记 📍"
  val note: String,
  val latitude: Double,
  val longitude: Double,
  val altitude: Double,
  val timestamp: Long = System.currentTimeMillis(),
) {
  fun formattedDate(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
  }

  fun formattedCoords(): String {
    val latStr = String.format(Locale.US, "%.5f° %s", Math.abs(latitude), if (latitude >= 0) "N" else "S")
    val lonStr = String.format(Locale.US, "%.5f° %s", Math.abs(longitude), if (longitude >= 0) "E" else "W")
    return "$latStr, $lonStr"
  }

  fun formattedAlt(): String {
    return String.format(Locale.US, "%.0f m", altitude)
  }

  fun toJsonObject(): JSONObject =
    JSONObject().apply {
      put("id", id)
      put("name", name)
      put("category", category)
      put("note", note)
      put("latitude", latitude)
      put("longitude", longitude)
      put("altitude", altitude)
      put("timestamp", timestamp)
    }

  companion object {
    val CATEGORIES = listOf("露营 ⛺", "钓鱼 🎣", "美景 🌄", "停车 🅿️", "美食 ☕", "笔记 📍")

    fun fromJsonObject(json: JSONObject): LocationWaypointRecord =
      LocationWaypointRecord(
        id = json.optString("id", UUID.randomUUID().toString()),
        name = json.optString("name", "未命名航点"),
        category = json.optString("category", "笔记 📍"),
        note = json.optString("note", ""),
        latitude = json.optDouble("latitude", 0.0),
        longitude = json.optDouble("longitude", 0.0),
        altitude = json.optDouble("altitude", 0.0),
        timestamp = json.optLong("timestamp", System.currentTimeMillis()),
      )
  }
}
