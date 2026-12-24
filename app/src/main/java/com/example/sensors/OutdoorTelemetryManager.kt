package com.example.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlin.math.pow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class WaypointPin(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val altitudeMeters: Double?,
)

data class OutdoorTelemetryState(
  val hasLocationPermission: Boolean = false,
  val isTrackingGps: Boolean = false,
  val hasLocationFix: Boolean = false,
  val latitude: Double? = null,
  val longitude: Double? = null,
  val gpsAltitudeMeters: Double? = null,
  val baroAltitudeMeters: Double? = null,
  val pressureHpa: Float? = null,
  val speedKmh: Float? = null,
  val accuracyMeters: Float? = null,
  val providerName: String = "STANDBY",
  val lastFixTimestampMs: Long? = null,
  val azimuthDegrees: Float? = null,
  val hasCompass: Boolean = false,
  val hasBarometer: Boolean = false,
  val satellitesVisible: Int = 0,
  val satellitesUsed: Int = 0,
  val pinnedWaypoint: WaypointPin? = null,
  val distanceToWaypointMeters: Float? = null,
  val bearingToWaypointDegrees: Float? = null,
)

class OutdoorTelemetryManager(private val context: Context) {
  private val locationManager =
    context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

  private val _state = MutableStateFlow(OutdoorTelemetryState())
  val state: StateFlow<OutdoorTelemetryState> = _state.asStateFlow()

  private var isListeningLocation = false
  private var isListeningSensors = false

  private val gravity = FloatArray(3)
  private val geomagnetic = FloatArray(3)
  private var hasGravity = false
  private var hasMagnetic = false
  private var smoothedAzimuth: Float? = null

  private val locationListener =
    LocationListener { location -> onNewLocation(location) }

  private val gnssCallback =
    object : GnssStatus.Callback() {
      override fun onSatelliteStatusChanged(status: GnssStatus) {
        var visible = 0
        var used = 0
        for (i in 0 until status.satelliteCount) {
          visible++
          if (status.usedInFix(i)) used++
        }
        _state.update { it.copy(satellitesVisible = visible, satellitesUsed = used) }
      }
    }

  private val sensorListener =
    object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
          Sensor.TYPE_PRESSURE -> {
            val hpa = event.values[0]
            val baroAlt = 44330.0 * (1.0 - (hpa / 1013.25).pow(0.19029495))
            _state.update {
              it.copy(pressureHpa = hpa, baroAltitudeMeters = baroAlt, hasBarometer = true)
            }
          }
          Sensor.TYPE_ROTATION_VECTOR -> {
            val rotMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
            SensorManager.getOrientation(rotMatrix, orientation)
            val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            updateAzimuth(deg)
          }
          Sensor.TYPE_ACCELEROMETER -> {
            System.arraycopy(event.values, 0, gravity, 0, 3)
            hasGravity = true
            computeFallbackOrientation()
          }
          Sensor.TYPE_MAGNETIC_FIELD -> {
            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
            hasMagnetic = true
            computeFallbackOrientation()
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

  private fun computeFallbackOrientation() {
    if (!hasGravity || !hasMagnetic) return
    val r = FloatArray(9)
    val i = FloatArray(9)
    if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
      val orientation = FloatArray(3)
      SensorManager.getOrientation(r, orientation)
      val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
      updateAzimuth(deg)
    }
  }

  private fun updateAzimuth(rawDeg: Float) {
    val prev = smoothedAzimuth
    val next =
      if (prev == null) {
        rawDeg
      } else {
        var delta = rawDeg - prev
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        ((prev + 0.18f * delta) + 360f) % 360f
      }
    smoothedAzimuth = next
    _state.update { it.copy(azimuthDegrees = next, hasCompass = true) }
  }

  fun checkPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val granted = fine || coarse
    _state.update { it.copy(hasLocationPermission = granted) }
    return granted
  }

  fun startSensors() {
    if (isListeningSensors) return
    val pressure = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
    val rotVec = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    pressure?.let {
      sensorManager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI)
      _state.update { st -> st.copy(hasBarometer = true) }
    }
    if (rotVec != null) {
      sensorManager.registerListener(sensorListener, rotVec, SensorManager.SENSOR_DELAY_UI)
      _state.update { st -> st.copy(hasCompass = true) }
    } else if (accel != null && mag != null) {
      sensorManager.registerListener(sensorListener, accel, SensorManager.SENSOR_DELAY_UI)
      sensorManager.registerListener(sensorListener, mag, SensorManager.SENSOR_DELAY_UI)
      _state.update { st -> st.copy(hasCompass = true) }
    }
    isListeningSensors = true
  }

  fun stopSensors() {
    if (!isListeningSensors) return
    sensorManager.unregisterListener(sensorListener)
    isListeningSensors = false
  }

  @SuppressLint("MissingPermission")
  fun startLocationUpdates() {
    if (!checkPermission()) return
    if (isListeningLocation) return

    runCatching {
      val gpsLast = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
      val netLast = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
      val bestLast =
        when {
          gpsLast != null && netLast != null ->
            if (gpsLast.time >= netLast.time) gpsLast else netLast
          else -> gpsLast ?: netLast
        }
      if (bestLast != null) onNewLocation(bestLast)

      if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
        locationManager.requestLocationUpdates(
          LocationManager.GPS_PROVIDER,
          1500L,
          1f,
          locationListener,
          Looper.getMainLooper(),
        )
      }
      if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
        locationManager.requestLocationUpdates(
          LocationManager.NETWORK_PROVIDER,
          3000L,
          3f,
          locationListener,
          Looper.getMainLooper(),
        )
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        locationManager.registerGnssStatusCallback(gnssCallback, null)
      }
      isListeningLocation = true
      _state.update { it.copy(isTrackingGps = true) }
    }
  }

  fun stopLocationUpdates() {
    if (!isListeningLocation) return
    runCatching {
      locationManager.removeUpdates(locationListener)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        locationManager.unregisterGnssStatusCallback(gnssCallback)
      }
    }
    isListeningLocation = false
    _state.update { it.copy(isTrackingGps = false) }
  }

  fun pinCurrentWaypoint() {
    val st = _state.value
    val lat = st.latitude ?: return
    val lon = st.longitude ?: return
    val alt = st.gpsAltitudeMeters ?: st.baroAltitudeMeters
    pinWaypoint(lat, lon, "BASECAMP")
  }

  fun pinWaypoint(lat: Double, lon: Double, name: String) {
    val alt = _state.value.gpsAltitudeMeters ?: _state.value.baroAltitudeMeters
    val pin = WaypointPin(name, lat, lon, alt)
    val curLat = _state.value.latitude
    val curLon = _state.value.longitude
    var dist: Float? = null
    var bearing: Float? = null
    if (curLat != null && curLon != null) {
      val results = FloatArray(2)
      Location.distanceBetween(curLat, curLon, lat, lon, results)
      dist = results[0]
      bearing = ((results[1] + 360f) % 360f)
    }
    _state.update {
      it.copy(
        pinnedWaypoint = pin,
        distanceToWaypointMeters = dist ?: 0f,
        bearingToWaypointDegrees = bearing ?: 0f,
      )
    }
  }

  fun clearWaypoint() {
    _state.update {
      it.copy(
        pinnedWaypoint = null,
        distanceToWaypointMeters = null,
        bearingToWaypointDegrees = null,
      )
    }
  }

  private fun onNewLocation(location: Location) {
    val pin = _state.value.pinnedWaypoint
    var dist: Float? = null
    var bearing: Float? = null
    if (pin != null) {
      val results = FloatArray(2)
      Location.distanceBetween(
        location.latitude,
        location.longitude,
        pin.latitude,
        pin.longitude,
        results,
      )
      dist = results[0]
      bearing = ((results[1] + 360f) % 360f)
    }
    _state.update {
      it.copy(
        hasLocationFix = true,
        latitude = location.latitude,
        longitude = location.longitude,
        gpsAltitudeMeters = if (location.hasAltitude()) location.altitude else it.gpsAltitudeMeters,
        speedKmh = if (location.hasSpeed()) location.speed * 3.6f else 0f,
        accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
        providerName = (location.provider ?: "GPS").uppercase(),
        lastFixTimestampMs = System.currentTimeMillis(),
        distanceToWaypointMeters = dist,
        bearingToWaypointDegrees = bearing,
      )
    }
  }
}
