package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.Posture
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Suit la position du téléphone pour les garde-fous (SPEC §3.5, ADR 0007), à partir des mêmes
 * échantillons que la détection :
 * - **proximité** : dernier état du capteur de proximité ;
 * - **à plat et immobile** : gravité (passe-bas lent de l'accéléromètre) presque entièrement sur Z,
 *   et peu de mouvement sur [DetectionConfig.stillnessWindow]. Le mouvement se mesure par la
 *   **médiane** de la rotation (ou, sans gyroscope, de l'écart à la gravité) : les taps eux-mêmes,
 *   brefs, ne la font pas monter, alors que la main qui tient le téléphone si.
 */
class PostureTracker(
    private val config: DetectionConfig,
) {
    private val windowNanos = config.stillnessWindow.inWholeNanoseconds
    private val rotation = SignalWindow(windowNanos)
    private val deviation = SignalWindow(windowNanos)
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    private var lastAccelerationNanos: Long? = null
    private var firstAccelerationNanos: Long? = null
    private var proximityNear: Boolean? = null

    /** Prend en compte un échantillon. */
    fun onSample(sample: SensorSample) {
        when (sample.type) {
            SensorType.ACCELEROMETER -> onAcceleration(sample)
            SensorType.GYROSCOPE -> rotation.add(sample.timestampNanos, norm(sample.x, sample.y, sample.z))
            SensorType.PROXIMITY -> proximityNear = sample.x == SensorSample.PROXIMITY_NEAR
        }
    }

    /** Position du téléphone à l'instant [nowNanos]. */
    fun posture(nowNanos: Long): Posture = Posture(proximityNear, isLyingFlat(nowNanos))

    private fun onAcceleration(sample: SensorSample) {
        val previous = lastAccelerationNanos
        if (previous == null) {
            gravityX = sample.x
            gravityY = sample.y
            gravityZ = sample.z
            firstAccelerationNanos = sample.timestampNanos
        } else {
            val dtSeconds = (sample.timestampNanos - previous).coerceAtLeast(0L) / NANOS_PER_SECOND
            val alpha = (dtSeconds / (GRAVITY_TIME_CONSTANT_SECONDS + dtSeconds)).toFloat()
            gravityX += alpha * (sample.x - gravityX)
            gravityY += alpha * (sample.y - gravityY)
            gravityZ += alpha * (sample.z - gravityZ)
        }
        lastAccelerationNanos = sample.timestampNanos
        deviation.add(sample.timestampNanos, norm(sample.x - gravityX, sample.y - gravityY, sample.z - gravityZ))
    }

    private fun isLyingFlat(nowNanos: Long): Boolean {
        val observedLongEnough = firstAccelerationNanos?.let { nowNanos - it >= windowNanos } ?: false
        if (!observedLongEnough || abs(gravityZ) < config.flatGravity) return false
        val from = nowNanos - windowNanos
        val medianRotation = rotation.medianIn(from, nowNanos)
        return if (medianRotation != null) {
            medianRotation <= config.maxStillRotation
        } else {
            (deviation.medianIn(from, nowNanos) ?: Float.MAX_VALUE) <= config.maxStillAcceleration
        }
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000.0

        /** Passe-bas lent (coupure ≈ 0,3 Hz) : la gravité ne suit pas les taps. */
        const val GRAVITY_TIME_CONSTANT_SECONDS = 1 / (2 * PI * 0.3)

        fun norm(
            x: Float,
            y: Float,
            z: Float,
        ): Float = sqrt(x * x + y * y + z * z)
    }
}
