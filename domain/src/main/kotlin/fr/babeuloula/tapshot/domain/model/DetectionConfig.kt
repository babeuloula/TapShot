package fr.babeuloula.tapshot.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Tous les paramètres de la détection, immuables (SPEC §3.2, §3.3) : valeurs par défaut, valeurs
 * calibrées et multiplicateur de sensibilité.
 *
 * Les valeurs par défaut sont des **valeurs de départ** (SPEC §0 règle 8) : chaque ajustement fait
 * à partir de traces réelles est tracé dans un ADR et dans `docs/detection.md`.
 *
 * @property tapCount nombre de taps du geste.
 * @property threshold seuil d'amplitude d'un tap sur l'axe Z filtré, avant sensibilité, en m/s².
 * @property noiseFloor bruit de fond du téléphone tenu en main, en m/s².
 * @property sensitivity cran de sensibilité, qui multiplie [threshold].
 * @property maxGap intervalle maximal entre deux taps d'une séquence.
 * @property minGap intervalle minimal entre deux taps : en dessous, le tap est ignoré.
 * @property maxRise durée maximale de la montée d'un tap, de la moitié du seuil jusqu'au pic.
 * @property maxFall durée maximale du retour sous la moitié du seuil après le pic.
 * @property zDominance rapport minimal entre le pic Z et le plus grand des pics X et Y.
 * @property maxGyroNorm norme maximale du gyroscope autour d'un tap, en rad/s.
 * @property gyroWindow fenêtre avant le début du choc où le gyroscope doit rester calme.
 * @property refractory période après un choc pendant laquelle les rebonds sont ignorés.
 * @property quietWindow fenêtre avant le premier tap où le signal doit rester calme.
 * @property quietFactor le signal de [quietWindow] doit rester sous [noiseFloor] × ce facteur.
 * @property cooldown période après un geste pendant laquelle rien n'est détecté.
 * @property highPassCutoffHz fréquence de coupure du filtre passe-haut qui retire la gravité.
 * @property backTapSign signe du premier pic sur l'axe Z pour un tap au dos : +1, vers l'utilisateur
 * (sens « dos » tranché au SPEC §16, figé par l'ADR 0017).
 * @property flatGravity gravité minimale sur l'axe Z pour un téléphone posé à plat, en m/s².
 * @property stillnessWindow fenêtre sur laquelle le téléphone doit être immobile pour être « posé ».
 * @property maxStillRotation rotation médiane maximale d'un téléphone posé, en rad/s.
 * @property maxStillAcceleration écart médian maximal à la gravité d'un téléphone posé sans
 * gyroscope, en m/s².
 */
data class DetectionConfig(
    val tapCount: TapCount = TapCount.DEFAULT,
    val threshold: Float = DEFAULT_THRESHOLD,
    val noiseFloor: Float = DEFAULT_NOISE_FLOOR,
    val sensitivity: Sensitivity = Sensitivity.DEFAULT,
    val maxGap: Duration = DEFAULT_MAX_GAP,
    val minGap: Duration = 100.milliseconds,
    val maxRise: Duration = 20.milliseconds,
    val maxFall: Duration = 40.milliseconds,
    val zDominance: Float = 2f,
    val maxGyroNorm: Float = 1.5f,
    val gyroWindow: Duration = 50.milliseconds,
    val refractory: Duration = 80.milliseconds,
    val quietWindow: Duration = 300.milliseconds,
    val quietFactor: Float = 3f,
    val cooldown: Duration = 1.5.seconds,
    val highPassCutoffHz: Float = 2f,
    val backTapSign: Int = 1,
    val flatGravity: Float = 9.3f,
    val stillnessWindow: Duration = 1.seconds,
    val maxStillRotation: Float = 0.05f,
    val maxStillAcceleration: Float = 0.15f,
) {
    init {
        require(threshold > 0f) { "Threshold must be positive, was $threshold" }
        require(noiseFloor >= 0f) { "Noise floor cannot be negative, was $noiseFloor" }
        require(maxGap in MAX_GAP_RANGE) { "Max gap must be in $MAX_GAP_RANGE, was $maxGap" }
        require(minGap < maxGap) { "Min gap ($minGap) must be shorter than max gap ($maxGap)" }
        require(backTapSign == 1 || backTapSign == -1) { "Back tap sign must be 1 or -1, was $backTapSign" }
    }

    /** Seuil effectivement appliqué : le seuil calibré multiplié par la sensibilité. */
    val effectiveThreshold: Float
        get() = threshold * sensitivity.thresholdMultiplier

    /** Valeurs de départ et construction depuis les réglages. */
    companion object {
        /**
         * Seuil par défaut, sans calibration, en m/s². Valeur de départ : un tap franc au dos d'un
         * téléphone tenu en main dépasse quelques m/s² sur l'axe Z filtré.
         */
        const val DEFAULT_THRESHOLD: Float = 3f

        /** Bruit de fond par défaut d'un téléphone tenu en main, en m/s². */
        const val DEFAULT_NOISE_FLOOR: Float = 0.2f

        /** Intervalle maximal par défaut entre deux taps. */
        val DEFAULT_MAX_GAP: Duration = 450.milliseconds

        /** Bornes de l'intervalle maximal, calibré ou non. */
        val MAX_GAP_RANGE: ClosedRange<Duration> = 250.milliseconds..700.milliseconds

        /**
         * Configuration des réglages de l'utilisateur : nombre de taps et sensibilité, plus la
         * calibration quand elle a été faite pour ce même nombre de taps. Une calibration faite pour
         * l'autre nombre de taps garde son seuil et son bruit de fond, mais pas son intervalle
         * maximal, propre au rythme du geste (SPEC §14).
         */
        fun from(
            tapCount: TapCount,
            sensitivity: Sensitivity,
            calibration: CalibrationResult?,
        ): DetectionConfig =
            DetectionConfig(
                tapCount = tapCount,
                threshold = calibration?.threshold ?: DEFAULT_THRESHOLD,
                noiseFloor = calibration?.noiseFloor ?: DEFAULT_NOISE_FLOOR,
                sensitivity = sensitivity,
                maxGap = calibration?.takeIf { it.tapCount == tapCount }?.maxGap ?: DEFAULT_MAX_GAP,
            )
    }
}
