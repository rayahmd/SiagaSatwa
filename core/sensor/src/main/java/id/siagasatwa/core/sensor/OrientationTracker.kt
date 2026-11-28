package id.siagasatwa.core.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.model.HeadingAccuracy
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import javax.inject.Inject
import javax.inject.Singleton

data class OrientationReading(
    /** Arah lensa kamera relatif utara magnetik (0–360°). Koreksi deklinasi ada di core:location. */
    val azimuthMagneticDeg: Double,
    /** Sudut lensa terhadap horizon: positif = di atas, negatif = di bawah. */
    val elevationDeg: Double,
    val rollDeg: Double,
    val accuracy: HeadingAccuracy,
    /** Kuat medan magnet (µT). > 65 µT kemungkinan dekat logam. */
    val magneticFieldUt: Float?,
    /** Kecepatan rotasi dari gyroscope (rad/s), untuk petunjuk foto buram (S8). */
    val rotationRateRadS: Float,
) {
    /** Sudut tunduk α (derajat di bawah horizon) untuk estimasi jarak S2. */
    val depressionDeg: Double get() = -elevationDeg
    val magneticInterference: Boolean get() = (magneticFieldUt ?: 0f) > 65f
    val isShaky: Boolean get() = rotationRateRadS > 1f
}

data class SensorAvailability(
    val rotationVector: Boolean,
    val accelerometer: Boolean,
    val magnetometer: Boolean,
    val gyroscope: Boolean,
) {
    /** Arah (S1) butuh rotation vector atau accelerometer + magnetometer. */
    val canAim: Boolean get() = rotationVector || (accelerometer && magnetometer)
    /** Jarak (S2) cukup dengan sudut tunduk dari accelerometer. */
    val canMeasureDistance: Boolean get() = rotationVector || accelerometer
}

/**
 * Membungkus SensorManager (PRD Bagian 8, S1/S2/S8/S10).
 * Sensor hanya terdaftar selama Flow dikoleksi — ViewModel layar Bidik Satwa
 * mengoleksinya dengan WhileSubscribed sehingga listener lepas saat layar ditutup.
 */
@Singleton
class OrientationTracker @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val availability = SensorAvailability(
        rotationVector = rotationSensor != null,
        accelerometer = accelSensor != null,
        magnetometer = magSensor != null,
        gyroscope = gyroSensor != null,
    )

    fun readings(): Flow<OrientationReading> = callbackFlow {
        val r = FloatArray(9)
        val orientation = FloatArray(3)
        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null
        var accuracy = HeadingAccuracy.MEDIUM
        var field: Float? = null
        var rate = 0f
        val useRotationVector = rotationSensor != null

        fun publish() {
            val dir = OrientationMath.cameraDirection(r)
            SensorManager.getOrientation(r, orientation)
            trySend(
                OrientationReading(
                    azimuthMagneticDeg = dir.azimuthDeg,
                    elevationDeg = dir.elevationDeg,
                    rollDeg = Math.toDegrees(orientation[2].toDouble()),
                    accuracy = accuracy,
                    magneticFieldUt = field,
                    rotationRateRadS = rate,
                ),
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(r, event.values)
                        publish()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        gravity = OrientationMath.lowPass(event.values, gravity)
                        if (!useRotationVector) {
                            val g = gravity
                            val m = geomagnetic
                            if (g != null && m != null && SensorManager.getRotationMatrix(r, null, g, m)) publish()
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        field = OrientationMath.magnitude(event.values)
                        geomagnetic = OrientationMath.lowPass(event.values, geomagnetic)
                    }
                    Sensor.TYPE_GYROSCOPE -> rate = OrientationMath.magnitude(event.values)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, value: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    accuracy = when (value) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> HeadingAccuracy.HIGH
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> HeadingAccuracy.MEDIUM
                        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> HeadingAccuracy.LOW
                        else -> HeadingAccuracy.UNRELIABLE
                    }
                }
            }
        }

        listOfNotNull(rotationSensor, accelSensor, magSensor, gyroSensor).forEach {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        awaitClose { sensorManager.unregisterListener(listener) }
    }.conflate()
}
