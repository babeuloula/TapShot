package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.model.SensorSample
import kotlin.math.PI

/**
 * Filtre passe-haut du premier ordre qui retire la gravité et les mouvements lents de
 * l'accéléromètre (SPEC §3.2), plutôt que `TYPE_LINEAR_ACCELERATION`, absent ou en retard sur
 * certains appareils.
 *
 * La gravité est estimée par un passe-bas dont le coefficient se calcule à chaque échantillon à
 * partir de l'écart réel entre deux horodatages : le filtre reste juste quand les capteurs livrent
 * moins vite que demandé ou sautent des échantillons (SPEC §14). Le signal filtré est la mesure
 * moins cette gravité.
 *
 * @param cutoffHz fréquence de coupure : ce qui est plus lent est retiré, un tap (≈ 50 Hz) passe.
 */
class HighPassFilter(
    cutoffHz: Float,
) {
    init {
        require(cutoffHz > 0f) { "Cutoff frequency must be positive, was $cutoffHz" }
    }

    private val timeConstantSeconds = 1.0 / (2 * PI * cutoffHz)
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    private var lastTimestampNanos: Long? = null

    /**
     * Retire la gravité de l'échantillon d'accéléromètre [sample]. Le premier échantillon sert à
     * initialiser la gravité : sa valeur filtrée est nulle.
     */
    fun filter(sample: SensorSample): FilteredAcceleration {
        val previous = lastTimestampNanos
        if (previous == null) {
            gravityX = sample.x
            gravityY = sample.y
            gravityZ = sample.z
        } else {
            // Un horodatage qui recule ou se répète ne fait pas bouger la gravité.
            val dtSeconds = (sample.timestampNanos - previous).coerceAtLeast(0L) / NANOS_PER_SECOND
            val alpha = (dtSeconds / (timeConstantSeconds + dtSeconds)).toFloat()
            gravityX += alpha * (sample.x - gravityX)
            gravityY += alpha * (sample.y - gravityY)
            gravityZ += alpha * (sample.z - gravityZ)
        }
        lastTimestampNanos = maxOf(sample.timestampNanos, previous ?: Long.MIN_VALUE)
        return FilteredAcceleration(
            sample.timestampNanos,
            sample.x - gravityX,
            sample.y - gravityY,
            sample.z - gravityZ,
        )
    }

    /** Oublie la gravité estimée : le prochain échantillon repart de zéro (reprise après une pause). */
    fun reset() {
        lastTimestampNanos = null
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000.0
    }
}

/**
 * Accélération sans gravité, en m/s².
 *
 * @property timestampNanos horodatage de l'échantillon d'origine.
 * @property x axe X filtré.
 * @property y axe Y filtré.
 * @property z axe Z filtré : positif vers l'utilisateur.
 */
data class FilteredAcceleration(
    val timestampNanos: Long,
    val x: Float,
    val y: Float,
    val z: Float,
)
