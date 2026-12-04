package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Repère les **taps candidats** dans le flux des capteurs (SPEC §3.2) : des chocs brefs au dos du
 * téléphone. Tous les seuils viennent de [config].
 *
 * Un choc commence quand l'axe Z filtré dépasse la moitié du seuil et finit quand il repasse
 * dessous. Il devient un candidat s'il remplit toutes ces conditions :
 * - **amplitude** : son pic sur Z atteint le seuil (× sensibilité) ;
 * - **netteté** : pic atteint en [DetectionConfig.maxRise] au plus, retour sous la moitié du seuil
 *   en [DetectionConfig.maxFall] au plus (marcher, poser le téléphone donne des pics larges) ;
 * - **dominance de Z** : pic Z ≥ [DetectionConfig.zDominance] × le plus grand des pics X et Y ;
 * - **sens** : sa première excursion part dans le sens d'un choc au dos ([DetectionConfig.backTapSign]) :
 *   un tap sur l'écran pousse dans l'autre sens ;
 * - **gyroscope calme** : la rotation reste sous [DetectionConfig.maxGyroNorm] pendant le choc et
 *   la fenêtre qui le précède (sinon c'est une manipulation). Sans gyroscope, ce critère est sauté :
 *   détection dégradée sur l'accéléromètre seul (SPEC §4.5).
 *
 * Après tout choc qui atteint le seuil, retenu ou non, une **période réfractaire** ignore ses
 * rebonds : les oscillations d'un tap sur l'écran ne deviennent pas un tap au dos.
 *
 * Le détecteur garde un état (filtre, choc en cours, historiques) : une instance par flux.
 */
class TapCandidateDetector(
    private val config: DetectionConfig,
) {
    private val filter = HighPassFilter(config.highPassCutoffHz)
    private val halfThreshold = config.effectiveThreshold / 2
    private val energy = SignalWindow(config.quietWindow.inWholeNanoseconds + HISTORY_MARGIN_NANOS)
    private val rotation = SignalWindow(config.gyroWindow.inWholeNanoseconds + HISTORY_MARGIN_NANOS)
    private var shock: Shock? = null
    private var refractoryUntilNanos = Long.MIN_VALUE

    /**
     * Fait avancer la détection d'un échantillon. Renvoie le tap candidat quand [sample] termine un
     * choc qui remplit tous les critères, `null` sinon.
     */
    fun onSample(sample: SensorSample): DetectedTap? =
        when (sample.type) {
            SensorType.ACCELEROMETER -> {
                onAcceleration(filter.filter(sample))
            }

            SensorType.GYROSCOPE -> {
                rotation.add(sample.timestampNanos, norm(sample.x, sample.y, sample.z))
                null
            }

            SensorType.PROXIMITY -> {
                null
            }
        }

    /** Repart de zéro : nouvelle gravité, aucun choc ni historique (après une pause de l'écoute). */
    fun reset() {
        filter.reset()
        energy.clear()
        rotation.clear()
        shock = null
        refractoryUntilNanos = Long.MIN_VALUE
    }

    private fun onAcceleration(acceleration: FilteredAcceleration): DetectedTap? {
        val t = acceleration.timestampNanos
        val current = shock
        val result =
            when {
                current != null -> {
                    continueShock(current, acceleration)
                }

                t >= refractoryUntilNanos && abs(acceleration.z) >= halfThreshold -> {
                    shock = Shock(acceleration)
                    null
                }

                else -> {
                    null
                }
            }
        energy.add(t, norm(acceleration.x, acceleration.y, acceleration.z))
        return result
    }

    private fun continueShock(
        current: Shock,
        acceleration: FilteredAcceleration,
    ): DetectedTap? {
        val t = acceleration.timestampNanos
        current.update(acceleration)
        val finished = abs(acceleration.z) < halfThreshold || t - current.peakNanos > config.maxFall.inWholeNanoseconds
        if (!finished) return null
        shock = null
        if (current.peak >= config.effectiveThreshold) {
            refractoryUntilNanos = current.peakNanos + config.refractory.inWholeNanoseconds
        }
        return current.takeIf { isTap(it, endNanos = t) }?.let { tap ->
            DetectedTap(
                startNanos = tap.startNanos,
                peakNanos = tap.peakNanos,
                amplitude = tap.peak,
                precedingEnergy =
                    energy.rmsIn(tap.startNanos - config.quietWindow.inWholeNanoseconds, tap.startNanos) ?: 0f,
            )
        }
    }

    private fun isTap(
        shock: Shock,
        endNanos: Long,
    ): Boolean =
        shock.peak >= config.effectiveThreshold &&
            shock.peakNanos - shock.startNanos <= config.maxRise.inWholeNanoseconds &&
            endNanos - shock.peakNanos <= config.maxFall.inWholeNanoseconds &&
            shock.peak >= config.zDominance * maxOf(shock.peakX, shock.peakY) &&
            shock.firstSign == config.backTapSign &&
            isRotationCalm(shock, endNanos)

    private fun isRotationCalm(
        shock: Shock,
        endNanos: Long,
    ): Boolean {
        val maxRotation = rotation.maxIn(shock.startNanos - config.gyroWindow.inWholeNanoseconds, endNanos)
        return maxRotation == null || maxRotation <= config.maxGyroNorm
    }

    /** Choc en cours d'observation : où et comment il a commencé, et ses pics sur chaque axe. */
    private class Shock(
        start: FilteredAcceleration,
    ) {
        val startNanos = start.timestampNanos
        val firstSign = start.z.sign.toInt()
        var peak = abs(start.z)
        var peakNanos = start.timestampNanos
        var peakX = abs(start.x)
        var peakY = abs(start.y)

        fun update(acceleration: FilteredAcceleration) {
            if (abs(acceleration.z) > peak) {
                peak = abs(acceleration.z)
                peakNanos = acceleration.timestampNanos
            }
            peakX = maxOf(peakX, abs(acceleration.x))
            peakY = maxOf(peakY, abs(acceleration.y))
        }
    }

    private companion object {
        /** Marge des historiques au-delà des fenêtres utiles, pour la durée du choc lui-même. */
        const val HISTORY_MARGIN_NANOS = 200_000_000L

        fun norm(
            x: Float,
            y: Float,
            z: Float,
        ): Float = sqrt(x * x + y * y + z * z)
    }
}

/**
 * Un tap candidat repéré par [TapCandidateDetector].
 *
 * @property startNanos début du choc (passage au-dessus de la moitié du seuil).
 * @property peakNanos instant du pic sur l'axe Z : l'instant du tap.
 * @property amplitude amplitude du pic sur l'axe Z filtré, en m/s².
 * @property precedingEnergy moyenne quadratique de la norme du signal filtré pendant la fenêtre de
 * calme qui précède le choc, en m/s² : sert à exiger le calme avant le premier tap (SPEC §3.3).
 */
data class DetectedTap(
    val startNanos: Long,
    val peakNanos: Long,
    val amplitude: Float,
    val precedingEnergy: Float,
)
