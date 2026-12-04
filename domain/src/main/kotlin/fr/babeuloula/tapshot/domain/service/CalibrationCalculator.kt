package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.model.CalibrationOutcome
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.model.TapCount
import java.time.Clock
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/**
 * Calcule une calibration (SPEC §3.4, ADR 0022) à partir de deux enregistrements : le téléphone tenu
 * immobile en main, puis l'utilisateur qui fait [CALIBRATION_GESTURES] fois le geste.
 *
 * - **Bruit de fond** : écart-type du signal filtré (moyenne quadratique de la norme de
 *   l'accélération sans gravité, mesurée comme le calme avant un geste), après la mise en route du
 *   filtre.
 * - **Taps** : détectés avec un seuil bas (bruit × [NOISE_FACTOR], jamais sous [MIN_TAP_AMPLITUDE])
 *   et tous les autres critères d'un tap ; regroupés en gestes dès qu'un intervalle dépasse la borne haute de `maxGap`. Seuls les
 *   gestes d'exactement N taps comptent ; il en faut au moins [MIN_GESTURES].
 * - **Seuil** = max(bruit × [NOISE_FACTOR], [AMPLITUDE_SHARE] × 20e centile des amplitudes).
 * - **maxGap** = plus grand intervalle observé × [GAP_MARGIN], borné à [DetectionConfig.MAX_GAP_RANGE].
 *
 * Le seuil enregistré est celui d'avant la sensibilité : le curseur le multiplie ensuite sans
 * refaire la calibration ([DetectionConfig.effectiveThreshold]).
 *
 * @param clock date de la calibration.
 */
class CalibrationCalculator(
    private val clock: Clock,
) {
    /**
     * Calibre le geste de [tapCount] taps à partir du bruit [stillSamples] et des gestes [gestureSamples],
     * chacun dans l'ordre des horodatages.
     */
    fun calculate(
        stillSamples: List<SensorSample>,
        gestureSamples: List<SensorSample>,
        tapCount: TapCount,
    ): CalibrationOutcome = calculate(noiseFloor(stillSamples), gestureSamples, tapCount)

    /** Calibre le geste de [tapCount] taps à partir d'un bruit de fond déjà mesuré ([noiseFloor]). */
    fun calculate(
        noiseFloor: Float,
        gestureSamples: List<SensorSample>,
        tapCount: TapCount,
    ): CalibrationOutcome {
        val detector = tapDetector(noiseFloor)
        val taps = gestureSamples.mapNotNull { detector.onSample(it) }
        val gestures = gestures(taps).filter { it.size == tapCount.taps }
        if (gestures.size < MIN_GESTURES) return CalibrationOutcome.NotEnoughGestures(gestures.size, MIN_GESTURES)

        val amplitudes = gestures.flatten().map { it.amplitude }
        val threshold = maxOf(noiseFloor * NOISE_FACTOR, AMPLITUDE_SHARE * percentile(amplitudes, AMPLITUDE_PERCENTILE))
        val largestGap = gestures.flatMap { it.zipWithNext { a, b -> b.peakNanos - a.peakNanos } }.max()
        val maxGap = (largestGap * GAP_MARGIN).nanoseconds
        return CalibrationOutcome.Calibrated(
            CalibrationResult(
                threshold = threshold,
                noiseFloor = noiseFloor,
                maxGap = maxGap.coerceIn(DetectionConfig.MAX_GAP_RANGE),
                tapCount = tapCount,
                calibratedAt = clock.instant(),
            ),
        )
    }

    /**
     * Bruit de fond du téléphone immobile [samples] : écart-type du signal filtré, après [FILTER_WARM_UP_NANOS] : le filtre part de la première
     * mesure et met quelques constantes de temps à s'en détacher. Jamais sous [MIN_NOISE_FLOOR].
     */
    fun noiseFloor(samples: List<SensorSample>): Float {
        val filter = HighPassFilter(DetectionConfig().highPassCutoffHz)
        val accelerations = samples.filter { it.type == SensorType.ACCELEROMETER }
        val warmUpEnd = (accelerations.firstOrNull()?.timestampNanos ?: 0L) + FILTER_WARM_UP_NANOS
        val squares =
            accelerations
                .map { filter.filter(it) }
                .filter { it.timestampNanos >= warmUpEnd }
                .map { it.x * it.x + it.y * it.y + it.z * it.z }
        val measured = if (squares.isEmpty()) 0f else sqrt(squares.average()).toFloat()
        return maxOf(measured, MIN_NOISE_FLOOR)
    }

    /**
     * Détecteur des taps de la calibration : seuil bas tiré de [noiseFloor], sensibilité neutre et tous
     * les autres critères d'un tap. Il sert aussi à compter les taps en direct pendant l'étape des gestes.
     */
    fun tapDetector(noiseFloor: Float): TapCandidateDetector =
        TapCandidateDetector(DetectionConfig(threshold = maxOf(noiseFloor * NOISE_FACTOR, MIN_TAP_AMPLITUDE)))

    /** Regroupe les taps en gestes : un intervalle plus long que tout `maxGap` possible en commence un autre. */
    private fun gestures(taps: List<DetectedTap>): List<List<DetectedTap>> {
        val longestGap = GESTURE_SPLIT.inWholeNanoseconds
        val gestures = mutableListOf<MutableList<DetectedTap>>()
        taps.forEach { tap ->
            val current = gestures.lastOrNull()
            if (current != null && tap.peakNanos - current.last().peakNanos <= longestGap) {
                current += tap
            } else {
                gestures += mutableListOf(tap)
            }
        }
        return gestures
    }

    /** Constantes de la calibration (SPEC §3.4). */
    companion object {
        /** Gestes demandés à l'utilisateur. */
        const val CALIBRATION_GESTURES: Int = 5

        /** Silence qui sépare deux gestes : plus long que tout `maxGap` possible. */
        val GESTURE_SPLIT: Duration = DetectionConfig.MAX_GAP_RANGE.endInclusive

        /** Gestes complets nécessaires pour calibrer. */
        const val MIN_GESTURES: Int = 3

        /** Le seuil ne descend jamais sous le bruit × ce facteur ; c'est aussi le seuil bas de détection. */
        const val NOISE_FACTOR: Float = 4f

        /** Part du 20e centile des amplitudes retenue comme seuil. */
        const val AMPLITUDE_SHARE: Float = 0.6f

        /** Centile des amplitudes : 80 % des taps de la calibration le dépassent. */
        const val AMPLITUDE_PERCENTILE: Double = 0.2

        /** Marge sur le plus grand intervalle observé. */
        const val GAP_MARGIN: Double = 1.3

        /**
         * Plancher du seuil bas de détection, en m/s² : bien sous tout tap volontaire, au-dessus des
         * pics du bruit d'un téléphone tenu en main, même quand le bruit mesuré à l'arrêt est
         * plus faible que celui de l'étape des taps.
         */
        const val MIN_TAP_AMPLITUDE: Float = 1f

        /** Plancher du bruit de fond, en m/s² : un bruit nul rendrait le calme avant un geste impossible. */
        const val MIN_NOISE_FLOOR: Float = 0.02f

        /** Mise en route du filtre passe-haut, ignorée dans la mesure du bruit (≈ 4 constantes de temps à 2 Hz). */
        private const val FILTER_WARM_UP_NANOS = 300_000_000L
    }
}

/**
 * Centile de rang le plus proche : la plus petite valeur telle qu'au moins [fraction] des valeurs
 * lui sont inférieures ou égales. [values] ne doit pas être vide.
 */
internal fun percentile(
    values: List<Float>,
    fraction: Double,
): Float {
    require(values.isNotEmpty()) { "Cannot take a percentile of no value" }
    require(fraction in 0.0..1.0) { "Fraction must be in 0..1, was $fraction" }
    val sorted = values.sorted()
    val rank = ceil(fraction * sorted.size).toInt().coerceIn(1, sorted.size)
    return sorted[rank - 1]
}
