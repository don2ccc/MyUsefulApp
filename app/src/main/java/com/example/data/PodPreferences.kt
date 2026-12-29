package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.life.LifeBarDimension
import com.example.security.PasscodeHasher
import com.example.security.PrivacyAuthMode
import com.example.security.PrivacyLockConfig
import com.example.security.PrivacyLockTimeout
import com.example.social.LedDisplayStyle
import com.example.social.LedMarqueeColorPreset
import com.example.social.LedMarqueeConfig
import com.example.social.LedSizeTier
import com.example.social.LedSpeedTier
import com.example.ui.theme.ShellFinish
import com.example.update.AppUpdatePrefsConfig
import com.example.update.AppUpdateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.podDataStore by preferencesDataStore(name = "pocketpod_prefs")

data class LifeProgressConfig(
  val birthYear: Int = 1996,
  val birthMonth: Int = 6,
  val birthDay: Int = 15,
  val expectedLifespanYears: Int = 80,
  val widgetDimension: LifeBarDimension = LifeBarDimension.ALL,
  val widgetDarkTheme: Boolean = false,
  val pinOnHome: Boolean = false,
)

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
  val lifeConfig: LifeProgressConfig = LifeProgressConfig(),
  val ledConfig: LedMarqueeConfig = LedMarqueeConfig(),
  val privacyLock: PrivacyLockConfig = PrivacyLockConfig(),
  val appUpdate: AppUpdatePrefsConfig = AppUpdatePrefsConfig(),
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

    // Life Progress Bar keys
    val LIFE_BIRTH_YEAR = intPreferencesKey("life_birth_year")
    val LIFE_BIRTH_MONTH = intPreferencesKey("life_birth_month")
    val LIFE_BIRTH_DAY = intPreferencesKey("life_birth_day")
    val LIFE_EXPECTED_YEARS = intPreferencesKey("life_expected_years")
    val LIFE_WIDGET_DIMENSION = stringPreferencesKey("life_widget_dimension")
    val LIFE_WIDGET_DARK = booleanPreferencesKey("life_widget_dark")
    val LIFE_PIN_ON_HOME = booleanPreferencesKey("life_pin_on_home")

    // LED Marquee keys
    val LED_TEXT = stringPreferencesKey("led_text")
    val LED_COLOR = stringPreferencesKey("led_color")
    val LED_STYLE = stringPreferencesKey("led_style")
    val LED_SPEED = stringPreferencesKey("led_speed")
    val LED_SIZE = stringPreferencesKey("led_size")
    val LED_LANDSCAPE = booleanPreferencesKey("led_landscape")
    val LED_BLINK = booleanPreferencesKey("led_blink")

    // Privacy Lock keys
    val PRIVACY_LOCK_ENABLED = booleanPreferencesKey("privacy_lock_enabled")
    val PRIVACY_AUTH_MODE = stringPreferencesKey("privacy_auth_mode")
    val PRIVACY_LOCK_TIMEOUT = stringPreferencesKey("privacy_lock_timeout")
    val PRIVACY_HIDE_RECENTS = booleanPreferencesKey("privacy_hide_recents")
    val PRIVACY_PASSCODE_HASH = stringPreferencesKey("privacy_passcode_hash")

    // GitHub Release Update Checker keys
    val UPDATE_AUTO_CHECK = booleanPreferencesKey("update_auto_check")
    val UPDATE_REPO_SLUG = stringPreferencesKey("update_repo_slug")
    val UPDATE_SKIPPED_TAG = stringPreferencesKey("update_skipped_tag")
    val UPDATE_LAST_CHECK_MS = androidx.datastore.preferences.core.longPreferencesKey("update_last_check_ms")
  }

  val settingsFlow: Flow<PodSettingsState> =
    context.podDataStore.data.map { prefs ->
      val finish =
        runCatching {
            ShellFinish.valueOf(prefs[Keys.SHELL_FINISH] ?: ShellFinish.WHITE.name)
          }
          .getOrDefault(ShellFinish.WHITE)
      val lifeDimension =
        runCatching {
            LifeBarDimension.valueOf(prefs[Keys.LIFE_WIDGET_DIMENSION] ?: LifeBarDimension.ALL.name)
          }
          .getOrDefault(LifeBarDimension.ALL)
      val ledColor =
        runCatching {
            LedMarqueeColorPreset.valueOf(prefs[Keys.LED_COLOR] ?: LedMarqueeColorPreset.WHITE.name)
          }
          .getOrDefault(LedMarqueeColorPreset.WHITE)
      val ledStyle =
        runCatching {
            LedDisplayStyle.valueOf(prefs[Keys.LED_STYLE] ?: LedDisplayStyle.DOT_MATRIX.name)
          }
          .getOrDefault(LedDisplayStyle.DOT_MATRIX)
      val ledSpeed =
        runCatching {
            LedSpeedTier.valueOf(prefs[Keys.LED_SPEED] ?: LedSpeedTier.NORMAL.name)
          }
          .getOrDefault(LedSpeedTier.NORMAL)
      val ledSize =
        runCatching {
            LedSizeTier.valueOf(prefs[Keys.LED_SIZE] ?: LedSizeTier.LARGE.name)
          }
          .getOrDefault(LedSizeTier.LARGE)

      val lifeConfig =
        LifeProgressConfig(
          birthYear = (prefs[Keys.LIFE_BIRTH_YEAR] ?: 1996).coerceIn(1920, 2025),
          birthMonth = (prefs[Keys.LIFE_BIRTH_MONTH] ?: 6).coerceIn(1, 12),
          birthDay = (prefs[Keys.LIFE_BIRTH_DAY] ?: 15).coerceIn(1, 31),
          expectedLifespanYears = (prefs[Keys.LIFE_EXPECTED_YEARS] ?: 80).coerceIn(30, 120),
          widgetDimension = lifeDimension,
          widgetDarkTheme = prefs[Keys.LIFE_WIDGET_DARK] ?: false,
          pinOnHome = prefs[Keys.LIFE_PIN_ON_HOME] ?: false,
        )

      val ledConfig =
        LedMarqueeConfig(
          text = prefs[Keys.LED_TEXT]?.takeIf { it.isNotBlank() } ?: LedMarqueeConfig.DEFAULT_TEXT,
          colorPreset = ledColor,
          style = ledStyle,
          speed = ledSpeed,
          size = ledSize,
          isLandscapeHold = prefs[Keys.LED_LANDSCAPE] ?: true,
          isBlinkEnabled = prefs[Keys.LED_BLINK] ?: false,
        )

      val privacyAuthMode =
        runCatching {
          PrivacyAuthMode.valueOf(
            prefs[Keys.PRIVACY_AUTH_MODE] ?: PrivacyAuthMode.SYSTEM_BIOMETRIC_OR_DEVICE.name
          )
        }.getOrDefault(PrivacyAuthMode.SYSTEM_BIOMETRIC_OR_DEVICE)
      val privacyTimeout =
        runCatching {
          PrivacyLockTimeout.valueOf(
            prefs[Keys.PRIVACY_LOCK_TIMEOUT] ?: PrivacyLockTimeout.ONE_MINUTE.name
          )
        }.getOrDefault(PrivacyLockTimeout.ONE_MINUTE)
      val privacyConfig =
        PrivacyLockConfig(
          enabled = prefs[Keys.PRIVACY_LOCK_ENABLED] ?: false,
          authMode = privacyAuthMode,
          lockTimeout = privacyTimeout,
          hideInRecents = prefs[Keys.PRIVACY_HIDE_RECENTS] ?: true,
          hasPasscode = !prefs[Keys.PRIVACY_PASSCODE_HASH].isNullOrBlank(),
        )

      val updateConfig =
        AppUpdatePrefsConfig(
          autoCheckEnabled = prefs[Keys.UPDATE_AUTO_CHECK] ?: true,
          repoSlug = AppUpdateUtils.normalizeRepoSlug(prefs[Keys.UPDATE_REPO_SLUG] ?: "")
            ?: AppUpdateUtils.DEFAULT_REPO_SLUG,
          skippedTag = prefs[Keys.UPDATE_SKIPPED_TAG] ?: "",
          lastCheckEpochMs = prefs[Keys.UPDATE_LAST_CHECK_MS] ?: 0L,
        )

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
        lifeConfig = lifeConfig,
        ledConfig = ledConfig,
        privacyLock = privacyConfig,
        appUpdate = updateConfig,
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

  suspend fun saveLifeProgressConfig(config: LifeProgressConfig) {
    val cleanYear = config.birthYear.coerceIn(1920, 2025)
    val cleanMonth = config.birthMonth.coerceIn(1, 12)
    val cleanDay = config.birthDay.coerceIn(1, 31)
    val cleanLife = config.expectedLifespanYears.coerceIn(30, 120)

    context.podDataStore.edit {
      it[Keys.LIFE_BIRTH_YEAR] = cleanYear
      it[Keys.LIFE_BIRTH_MONTH] = cleanMonth
      it[Keys.LIFE_BIRTH_DAY] = cleanDay
      it[Keys.LIFE_EXPECTED_YEARS] = cleanLife
      it[Keys.LIFE_WIDGET_DIMENSION] = config.widgetDimension.name
      it[Keys.LIFE_WIDGET_DARK] = config.widgetDarkTheme
      it[Keys.LIFE_PIN_ON_HOME] = config.pinOnHome
    }

    // Mirror synchronously for AppWidgetProvider reads without blocking BroadcastReceiver
    context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE).edit()
      .putInt("birth_year", cleanYear)
      .putInt("birth_month", cleanMonth)
      .putInt("birth_day", cleanDay)
      .putInt("expected_years", cleanLife)
      .putString("dimension", config.widgetDimension.name)
      .putBoolean("dark_theme", config.widgetDarkTheme)
      .apply()
  }

  suspend fun saveLedMarqueeConfig(config: LedMarqueeConfig) {
    val cleanText = config.text.take(80)
    context.podDataStore.edit {
      it[Keys.LED_TEXT] = cleanText.ifBlank { LedMarqueeConfig.DEFAULT_TEXT }
      it[Keys.LED_COLOR] = config.colorPreset.name
      it[Keys.LED_STYLE] = config.style.name
      it[Keys.LED_SPEED] = config.speed.name
      it[Keys.LED_SIZE] = config.size.name
      it[Keys.LED_LANDSCAPE] = config.isLandscapeHold
      it[Keys.LED_BLINK] = config.isBlinkEnabled
    }
  }

  suspend fun savePrivacyLockConfig(
    enabled: Boolean,
    authMode: PrivacyAuthMode,
    lockTimeout: PrivacyLockTimeout,
    hideInRecents: Boolean,
  ) {
    context.podDataStore.edit {
      it[Keys.PRIVACY_LOCK_ENABLED] = enabled
      it[Keys.PRIVACY_AUTH_MODE] = authMode.name
      it[Keys.PRIVACY_LOCK_TIMEOUT] = lockTimeout.name
      it[Keys.PRIVACY_HIDE_RECENTS] = hideInRecents
    }
    // Mirror non-secret booleans synchronously so MainActivity can apply FLAG_SECURE & lock shield on frame 0
    context.getSharedPreferences(PRIVACY_PREFS_NAME, Context.MODE_PRIVATE).edit()
      .putBoolean("enabled", enabled)
      .putBoolean("hide_in_recents", hideInRecents)
      .apply()
  }

  suspend fun savePrivacyPasscode(pin: String) {
    val hashed = PasscodeHasher.hashPin(pin)
    context.podDataStore.edit {
      it[Keys.PRIVACY_PASSCODE_HASH] = hashed
    }
  }

  suspend fun clearPrivacyPasscode() {
    context.podDataStore.edit {
      it.remove(Keys.PRIVACY_PASSCODE_HASH)
    }
  }

  suspend fun verifyPrivacyPasscode(pin: String): Boolean {
    val prefs = context.podDataStore.data.first()
    return PasscodeHasher.verifyPin(pin, prefs[Keys.PRIVACY_PASSCODE_HASH])
  }

  suspend fun setUpdateAutoCheckEnabled(enabled: Boolean) {
    context.podDataStore.edit { it[Keys.UPDATE_AUTO_CHECK] = enabled }
  }

  suspend fun setUpdateRepoSlug(repoSlug: String) {
    val clean = AppUpdateUtils.normalizeRepoSlug(repoSlug) ?: AppUpdateUtils.DEFAULT_REPO_SLUG
    context.podDataStore.edit {
      it[Keys.UPDATE_REPO_SLUG] = clean
      it[Keys.UPDATE_SKIPPED_TAG] = ""
      it[Keys.UPDATE_LAST_CHECK_MS] = 0L
    }
  }

  suspend fun setSkippedUpdateTag(tag: String) {
    context.podDataStore.edit { it[Keys.UPDATE_SKIPPED_TAG] = tag.trim() }
  }

  suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
    context.podDataStore.edit { it[Keys.UPDATE_LAST_CHECK_MS] = epochMs }
  }

  suspend fun readAppUpdateConfig(): AppUpdatePrefsConfig {
    val prefs = context.podDataStore.data.first()
    return AppUpdatePrefsConfig(
      autoCheckEnabled = prefs[Keys.UPDATE_AUTO_CHECK] ?: true,
      repoSlug = AppUpdateUtils.normalizeRepoSlug(prefs[Keys.UPDATE_REPO_SLUG] ?: "")
        ?: AppUpdateUtils.DEFAULT_REPO_SLUG,
      skippedTag = prefs[Keys.UPDATE_SKIPPED_TAG] ?: "",
      lastCheckEpochMs = prefs[Keys.UPDATE_LAST_CHECK_MS] ?: 0L,
    )
  }

  companion object {
    const val WIDGET_PREFS_NAME = "life_progress_widget_prefs"
    const val PRIVACY_PREFS_NAME = "marmot_privacy_lock_prefs"

    fun isPrivacyLockEnabledSync(context: Context): Boolean =
      context.getSharedPreferences(PRIVACY_PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean("enabled", false)

    fun isHideInRecentsSync(context: Context): Boolean {
      val sp = context.getSharedPreferences(PRIVACY_PREFS_NAME, Context.MODE_PRIVATE)
      return sp.getBoolean("enabled", false) && sp.getBoolean("hide_in_recents", true)
    }

    fun loadWidgetLifeConfig(context: Context): LifeProgressConfig {
      val sp = context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)
      val dim =
        runCatching {
          LifeBarDimension.valueOf(sp.getString("dimension", LifeBarDimension.ALL.name) ?: LifeBarDimension.ALL.name)
        }.getOrDefault(LifeBarDimension.ALL)
      return LifeProgressConfig(
        birthYear = sp.getInt("birth_year", 1996).coerceIn(1920, 2025),
        birthMonth = sp.getInt("birth_month", 6).coerceIn(1, 12),
        birthDay = sp.getInt("birth_day", 15).coerceIn(1, 31),
        expectedLifespanYears = sp.getInt("expected_years", 80).coerceIn(30, 120),
        widgetDimension = dim,
        widgetDarkTheme = sp.getBoolean("dark_theme", false),
        pinOnHome = false,
      )
    }
  }
}
