package com.example.location

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.example.domain.GeoLocation
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class CompassReading(
    val magneticAzimuthDeg: Double = 0.0,
    val trueAzimuthDeg: Double = 0.0,
    val magneticDeclinationDeg: Double = 0.0,
    val accuracy: Int = SensorManager.SENSOR_STATUS_UNRELIABLE,
    val hasCompassSensor: Boolean = true
)

class CompassSensorManager(
    private val context: Context,
    private val onReading: (CompassReading) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private val rotationVectorSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var smoothedSin = 0.0
    private var smoothedCos = 1.0
    private var hasFirstReading = false
    private var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
    private var currentDeclinationDeg = 0.0

    val isSupported: Boolean
        get() = rotationVectorSensor != null || (accelerometer != null && magnetometer != null)

    fun updateLocation(location: GeoLocation) {
        currentDeclinationDeg = runCatching {
            GeomagneticField(
                location.latitude.toFloat(),
                location.longitude.toFloat(),
                location.elevationMeters.toFloat(),
                System.currentTimeMillis()
            ).declination.toDouble()
        }.getOrDefault(0.0)
    }

    fun start() {
        val sm = sensorManager ?: run {
            onReading(CompassReading(hasCompassSensor = false))
            return
        }
        if (!isSupported) {
            onReading(CompassReading(magneticDeclinationDeg = currentDeclinationDeg, hasCompassSensor = false))
            return
        }
        if (rotationVectorSensor != null) {
            sm.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelerometer?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            magnetometer?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val validMatrix = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val alpha = 0.8f
                gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
                gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
                gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]
                hasGravity = true
                if (hasGeomagnetic) {
                    SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                } else false
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val alpha = 0.8f
                geomagnetic[0] = alpha * geomagnetic[0] + (1 - alpha) * event.values[0]
                geomagnetic[1] = alpha * geomagnetic[1] + (1 - alpha) * event.values[1]
                geomagnetic[2] = alpha * geomagnetic[2] + (1 - alpha) * event.values[2]
                hasGeomagnetic = true
                if (hasGravity) {
                    SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                } else false
            }
            else -> false
        }

        if (!validMatrix) return

        // Remap axes strictly via DisplayManager for API 24-37+ safety
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientationAngles)

        val rawRad = orientationAngles[0].toDouble()
        val filterAlpha = if (!hasFirstReading) 0.0 else 0.82
        smoothedSin = filterAlpha * smoothedSin + (1.0 - filterAlpha) * sin(rawRad)
        smoothedCos = filterAlpha * smoothedCos + (1.0 - filterAlpha) * cos(rawRad)
        hasFirstReading = true

        val magneticDeg = (Math.toDegrees(atan2(smoothedSin, smoothedCos)) + 360.0) % 360.0
        val trueDeg = (magneticDeg + currentDeclinationDeg + 360.0) % 360.0

        onReading(
            CompassReading(
                magneticAzimuthDeg = magneticDeg,
                trueAzimuthDeg = trueDeg,
                magneticDeclinationDeg = currentDeclinationDeg,
                accuracy = lastAccuracy,
                hasCompassSensor = true
            )
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
            lastAccuracy = accuracy
        }
    }
}
