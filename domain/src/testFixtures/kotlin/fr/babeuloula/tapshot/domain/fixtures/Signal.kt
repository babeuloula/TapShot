package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds

/**
 * Signal synthétique d'accéléromètre et de gyroscope, fonction du temps (SPEC §10, niveau 1).
 *
 * Les signaux s'additionnent (`stillNoise(2.seconds) + aTap(at = 500.milliseconds)`) : chacun ne
 * contribue que sur son intervalle `[start, end)`, et [samples] l'échantillonne comme le ferait
 * `SensorManager`, gravité comprise, sur l'union de ces intervalles.
 *
 * @property start début du signal, relatif au début de l'enregistrement.
 * @property end fin du signal (exclue).
 */
class Signal internal constructor(
    val start: Duration,
    val end: Duration,
    private val acceleration: (Duration) -> Vector3,
    private val rotation: (Duration) -> Vector3,
) {
    init {
        require(start <= end) { "A signal cannot end ($end) before it starts ($start)" }
    }

    /** Durée couverte par le signal. */
    val duration: Duration
        get() = end - start

    /** Accélération propre (sans gravité) à l'instant [t], nulle hors du signal. */
    fun accelerationAt(t: Duration): Vector3 = if (t in this) acceleration(t) else Vector3.ZERO

    /** Vitesse angulaire à l'instant [t], nulle hors du signal. */
    fun rotationAt(t: Duration): Vector3 = if (t in this) rotation(t) else Vector3.ZERO

    /** Superpose deux signaux : leurs contributions s'additionnent, leurs intervalles s'unissent. */
    operator fun plus(other: Signal): Signal =
        Signal(
            start = minOf(start, other.start),
            end = maxOf(end, other.end),
            acceleration = { accelerationAt(it) + other.accelerationAt(it) },
            rotation = { rotationAt(it) + other.rotationAt(it) },
        )

    /** Vrai si [t] est dans `[start, end)`. */
    operator fun contains(t: Duration): Boolean = t >= start && t < end

    /**
     * Échantillons du signal, triés par horodatage : à chaque période, un échantillon d'accéléromètre
     * (gravité [gravity] comprise) puis, si [withGyroscope], un échantillon de gyroscope.
     *
     * @param rateHz fréquence d'échantillonnage, 200 Hz comme `AndroidSensorStream` (SPEC §5.3).
     * @param gravity gravité vue par le téléphone, en main par défaut.
     * @param withGyroscope faux pour simuler un appareil sans gyroscope (SPEC §14).
     * @param originNanos horodatage du début du signal, en nanosecondes monotones.
     */
    fun samples(
        rateHz: Int = SAMPLE_RATE_HZ,
        gravity: Vector3 = Gravity.IN_HAND,
        withGyroscope: Boolean = true,
        originNanos: Long = 0L,
    ): List<SensorSample> {
        require(rateHz > 0) { "Sample rate must be positive, was $rateHz" }
        val periodNanos = NANOS_PER_SECOND / rateHz
        val first = start.inWholeNanoseconds.ceilTo(periodNanos)
        return generateSequence(first) { it + periodNanos }
            .takeWhile { it < end.inWholeNanoseconds }
            .flatMap { nanos ->
                val t = nanos.nanoseconds
                val timestamp = originNanos + nanos
                val accel = gravity + acceleration(t)
                val gyro = rotation(t)
                sequenceOf(SensorSample(SensorType.ACCELEROMETER, timestamp, accel.x, accel.y, accel.z)) +
                    if (withGyroscope) {
                        sequenceOf(SensorSample(SensorType.GYROSCOPE, timestamp, gyro.x, gyro.y, gyro.z))
                    } else {
                        emptySequence()
                    }
            }.toList()
    }

    /** Constantes d'échantillonnage. */
    companion object {
        /** Fréquence des capteurs demandée par l'application (période de 5 ms). */
        const val SAMPLE_RATE_HZ: Int = 200

        /** Période d'échantillonnage à [SAMPLE_RATE_HZ]. */
        val SAMPLE_PERIOD: Duration = 5.milliseconds

        private const val NANOS_PER_SECOND = 1_000_000_000L
    }
}

private fun Long.ceilTo(step: Long): Long = if (this % step == 0L) this else (this / step + 1) * step

/** Gravités types, en m/s², selon la façon dont le téléphone est tenu. */
object Gravity {
    /** Accélération de la pesanteur. */
    const val G: Float = 9.81f

    /** Téléphone tenu en main, incliné d'environ 45° vers l'utilisateur. */
    val IN_HAND: Vector3 = Vector3(0f, 6.94f, 6.94f)

    /** Téléphone posé à plat sur une table, écran vers le haut. */
    val FLAT: Vector3 = Vector3(0f, 0f, G)
}
