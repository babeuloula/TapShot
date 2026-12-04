package fr.babeuloula.tapshot.domain.model

import java.time.Instant
import kotlin.time.Duration

/**
 * Résultat d'une calibration (SPEC §3.4, §6) : les valeurs mesurées sur le geste de l'utilisateur,
 * qui remplacent les valeurs par défaut de [DetectionConfig].
 *
 * @property threshold seuil d'amplitude d'un tap sur l'axe Z filtré, en m/s².
 * @property noiseFloor bruit de fond du téléphone tenu en main (écart-type du signal filtré), en m/s².
 * @property maxGap intervalle maximal entre deux taps, déjà borné à [DetectionConfig.MAX_GAP_RANGE].
 * @property tapCount nombre de taps du geste calibré.
 * @property calibratedAt date de la calibration.
 */
data class CalibrationResult(
    val threshold: Float,
    val noiseFloor: Float,
    val maxGap: Duration,
    val tapCount: TapCount,
    val calibratedAt: Instant,
) {
    init {
        require(threshold > 0f) { "Threshold must be positive, was $threshold" }
        require(noiseFloor >= 0f) { "Noise floor cannot be negative, was $noiseFloor" }
        require(maxGap in DetectionConfig.MAX_GAP_RANGE) {
            "Max gap must be in ${DetectionConfig.MAX_GAP_RANGE}, was $maxGap"
        }
    }
}
