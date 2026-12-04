package fr.babeuloula.tapshot.data.sensor

import android.hardware.Sensor
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType

/**
 * Traduit un événement de `SensorManager` en [SensorSample] du domaine.
 *
 * La proximité est ramenée à deux états (ADR 0007) : chaque capteur a son échelle (binaire
 * 0 / 5 cm, ou 0 / 1…), mais tous signalent « proche » par une distance inférieure à leur portée
 * maximale, comme le recommande la documentation d'Android.
 *
 * @return l'échantillon, ou `null` pour un capteur que la détection n'utilise pas.
 */
internal fun sensorSampleOf(
    sensorType: Int,
    timestampNanos: Long,
    values: FloatArray,
    proximityMaxRange: Float,
): SensorSample? =
    when (sensorType) {
        Sensor.TYPE_ACCELEROMETER -> {
            SensorSample(SensorType.ACCELEROMETER, timestampNanos, values[0], values[1], values[2])
        }

        Sensor.TYPE_GYROSCOPE -> {
            SensorSample(SensorType.GYROSCOPE, timestampNanos, values[0], values[1], values[2])
        }

        Sensor.TYPE_PROXIMITY -> {
            val near = values[0] < proximityMaxRange
            val state = if (near) SensorSample.PROXIMITY_NEAR else SensorSample.PROXIMITY_FAR
            SensorSample(SensorType.PROXIMITY, timestampNanos, state, 0f, 0f)
        }

        else -> {
            null
        }
    }

/** Type Android de chaque capteur du domaine. */
internal val SensorType.androidType: Int
    get() =
        when (this) {
            SensorType.ACCELEROMETER -> Sensor.TYPE_ACCELEROMETER
            SensorType.GYROSCOPE -> Sensor.TYPE_GYROSCOPE
            SensorType.PROXIMITY -> Sensor.TYPE_PROXIMITY
        }
