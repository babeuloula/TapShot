package fr.babeuloula.tapshot.domain.model

/**
 * Sensibilité du geste : un curseur à cinq crans qui multiplie le seuil de détection sans refaire
 * la calibration (SPEC §3.4).
 *
 * Plus la sensibilité est haute, plus le seuil est bas : le cran 0 multiplie le seuil par 1,4, le
 * cran 4 par 0,7 (ADR 0008).
 *
 * @property step cran du curseur, de [MIN_STEP] à [MAX_STEP].
 */
@JvmInline
value class Sensitivity(
    val step: Int,
) {
    init {
        require(step in MIN_STEP..MAX_STEP) { "Sensitivity step must be in $MIN_STEP..$MAX_STEP, was $step" }
    }

    /** Multiplicateur appliqué au seuil calibré. */
    val thresholdMultiplier: Float
        get() = THRESHOLD_MULTIPLIERS[step]

    /** Bornes et valeur par défaut du curseur. */
    companion object {
        /** Cran le moins sensible. */
        const val MIN_STEP: Int = 0

        /** Cran le plus sensible. */
        const val MAX_STEP: Int = 4

        /** Cran du milieu : le seuil calibré tel quel. */
        val DEFAULT: Sensitivity = Sensitivity(2)

        private val THRESHOLD_MULTIPLIERS = floatArrayOf(1.4f, 1.2f, 1f, 0.85f, 0.7f)
    }
}
