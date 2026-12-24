package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ShellFinish
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.podDataStore by preferencesDataStore(name = "pocketpod_prefs")

data class PodSettingsState(
  val shellFinish: ShellFinish = ShellFinish.WHITE,
  val wheelClickSound: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val a4ReferenceHz: Int = 440,
  val workoutWorkSeconds: Int = 45,
  val workoutRestSeconds: Int = 15,
  val workoutRounds: Int = 6,
  val focusMinutes: Int = 25,
  val homeMotto: String = DEFAULT_HOME_MOTTO,
) {
  companion object {
    const val DEFAULT_HOME_MOTTO = "保持好奇，随时出发"
  }
}

class PodPreferencesRepository(private val context: Context) {

  private object Keys {
    val SHELL_FINISH = stringPreferencesKey("shell_finish")
    val WHEEL_CLICK_SOUND = booleanPreferencesKey("wheel_click_sound")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val A4_REFERENCE_HZ = intPreferencesKey("a4_reference_hz")
    val WORKOUT_WORK_SEC = intPreferencesKey("workout_work_sec")
    val WORKOUT_REST_SEC = intPreferencesKey("workout_rest_sec")
    val WORKOUT_ROUNDS = intPreferencesKey("workout_rounds")
    val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
    val SAVED_PLANS_JSON = stringPreferencesKey("saved_plans_json")
    val WORKOUT_RECORDS_JSON = stringPreferencesKey("workout_records_json")
    val LOCATION_WAYPOINTS_JSON = stringPreferencesKey("location_waypoints_json")
    val HOME_MOTTO = stringPreferencesKey("home_motto")
  }

  val settingsFlow: Flow<PodSettingsState> =
    context.podDataStore.data.map { prefs ->
      val finish =
        runCatching {
            ShellFinish.valueOf(prefs[Keys.SHELL_FINISH] ?: ShellFinish.WHITE.name)
          }
          .getOrDefault(ShellFinish.WHITE)
      PodSettingsState(
        shellFinish = finish,
        wheelClickSound = prefs[Keys.WHEEL_CLICK_SOUND] ?: true,
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        a4ReferenceHz = (prefs[Keys.A4_REFERENCE_HZ] ?: 440).coerceIn(432, 446),
        workoutWorkSeconds = (prefs[Keys.WORKOUT_WORK_SEC] ?: 45).coerceIn(10, 300),
        workoutRestSeconds = (prefs[Keys.WORKOUT_REST_SEC] ?: 15).coerceIn(5, 180),
        workoutRounds = (prefs[Keys.WORKOUT_ROUNDS] ?: 6).coerceIn(1, 30),
        focusMinutes = (prefs[Keys.FOCUS_MINUTES] ?: 25).coerceIn(1, 90),
        homeMotto = prefs[Keys.HOME_MOTTO]?.takeIf { it.isNotBlank() } ?: PodSettingsState.DEFAULT_HOME_MOTTO,
      )
    }

  val customPlansFlow: Flow<List<WorkoutPlan>> =
    context.podDataStore.data.map { prefs ->
      val jsonStr = prefs[Keys.SAVED_PLANS_JSON]
      if (jsonStr.isNullOrBlank()) {
        emptyList()
      } else {
        runCatching {
          val array = JSONArray(jsonStr)
          (0 until array.length()).map { i ->
            WorkoutPlan.fromJsonObject(array.getJSONObject(i))
          }
        }.getOrDefault(emptyList())
      }
    }

  val workoutRecordsFlow: Flow<List<WorkoutRecord>> =
    context.podDataStore.data.map { prefs ->
      val jsonStr = prefs[Keys.WORKOUT_RECORDS_JSON]
      if (jsonStr.isNullOrBlank()) {
        emptyList()
      } else {
        runCatching {
          val array = JSONArray(jsonStr)
          (0 until array.length()).map { i ->
            WorkoutRecord.fromJsonObject(array.getJSONObject(i))
          }
        }.getOrDefault(emptyList())
      }
    }

  val locationWaypointsFlow: Flow<List<LocationWaypointRecord>> =
    context.podDataStore.data.map { prefs ->
      val jsonStr = prefs[Keys.LOCATION_WAYPOINTS_JSON]
      if (jsonStr.isNullOrBlank()) {
        emptyList()
      } else {
        runCatching {
          val array = JSONArray(jsonStr)
          (0 until array.length()).map { i ->
            LocationWaypointRecord.fromJsonObject(array.getJSONObject(i))
          }
        }.getOrDefault(emptyList())
      }
    }

  suspend fun setShellFinish(finish: ShellFinish) {
    context.podDataStore.edit { it[Keys.SHELL_FINISH] = finish.name }
  }

  suspend fun setWheelClickSound(enabled: Boolean) {
    context.podDataStore.edit { it[Keys.WHEEL_CLICK_SOUND] = enabled }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.podDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
  }

  suspend fun setA4ReferenceHz(hz: Int) {
    context.podDataStore.edit { it[Keys.A4_REFERENCE_HZ] = hz.coerceIn(432, 446) }
  }

  suspend fun setWorkoutConfig(workSec: Int, restSec: Int, rounds: Int) {
    context.podDataStore.edit {
      it[Keys.WORKOUT_WORK_SEC] = workSec.coerceIn(10, 300)
      it[Keys.WORKOUT_REST_SEC] = restSec.coerceIn(5, 180)
      it[Keys.WORKOUT_ROUNDS] = rounds.coerceIn(1, 30)
    }
  }

  suspend fun saveCustomWorkoutPlan(plan: WorkoutPlan, existingList: List<WorkoutPlan>) {
    val newList = existingList.filterNot { it.id == plan.id } + plan
    val array = JSONArray()
    newList.forEach { array.put(it.toJsonObject()) }
    context.podDataStore.edit { it[Keys.SAVED_PLANS_JSON] = array.toString() }
  }

  suspend fun deleteCustomWorkoutPlan(planId: String, existingList: List<WorkoutPlan>) {
    val newList = existingList.filterNot { it.id == planId }
    val array = JSONArray()
    newList.forEach { array.put(it.toJsonObject()) }
    context.podDataStore.edit { it[Keys.SAVED_PLANS_JSON] = array.toString() }
  }

  suspend fun addWorkoutRecord(record: WorkoutRecord, existingList: List<WorkoutRecord>) {
    val newList = (listOf(record) + existingList).take(50)
    val array = JSONArray()
    newList.forEach { array.put(it.toJsonObject()) }
    context.podDataStore.edit { it[Keys.WORKOUT_RECORDS_JSON] = array.toString() }
  }

  suspend fun clearWorkoutRecords() {
    context.podDataStore.edit { it.remove(Keys.WORKOUT_RECORDS_JSON) }
  }

  suspend fun saveLocationWaypoint(waypoint: LocationWaypointRecord, existingList: List<LocationWaypointRecord>) {
    val newList = listOf(waypoint) + existingList.filterNot { it.id == waypoint.id }
    val array = JSONArray()
    newList.forEach { array.put(it.toJsonObject()) }
    context.podDataStore.edit { it[Keys.LOCATION_WAYPOINTS_JSON] = array.toString() }
  }

  suspend fun deleteLocationWaypoint(waypointId: String, existingList: List<LocationWaypointRecord>) {
    val newList = existingList.filterNot { it.id == waypointId }
    val array = JSONArray()
    newList.forEach { array.put(it.toJsonObject()) }
    context.podDataStore.edit { it[Keys.LOCATION_WAYPOINTS_JSON] = array.toString() }
  }

  suspend fun clearLocationWaypoints() {
    context.podDataStore.edit { it.remove(Keys.LOCATION_WAYPOINTS_JSON) }
  }

  suspend fun setFocusMinutes(minutes: Int) {
    context.podDataStore.edit { it[Keys.FOCUS_MINUTES] = minutes.coerceIn(1, 90) }
  }

  suspend fun setHomeMotto(motto: String) {
    val clean = motto.trim().take(40).ifBlank { PodSettingsState.DEFAULT_HOME_MOTTO }
    context.podDataStore.edit { it[Keys.HOME_MOTTO] = clean }
  }
}
