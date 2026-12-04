package fr.babeuloula.tapshot.domain.model

import kotlin.time.Duration

/** Étape du bruit de fond de la calibration : le téléphone tenu immobile en main (SPEC §3.4). */
sealed interface NoiseMeasurement {
    /**
     * Mesure en cours.
     *
     * @property elapsed temps déjà enregistré, d'après les horodatages des capteurs.
     */
    data class Progress(
        val elapsed: Duration,
    ) : NoiseMeasurement

    /**
     * Mesure terminée.
     *
     * @property noiseFloor bruit de fond mesuré, en m/s².
     */
    data class Measured(
        val noiseFloor: Float,
    ) : NoiseMeasurement
}

/** Étape des gestes de la calibration : l'utilisateur fait plusieurs fois le geste (SPEC §3.4). */
sealed interface GestureRecording {
    /**
     * Enregistrement en cours, compté en direct.
     *
     * @property taps taps détectés jusqu'ici.
     * @property gestures gestes commencés jusqu'ici, complets ou non.
     */
    data class Progress(
        val taps: Int,
        val gestures: Int,
    ) : GestureRecording

    /**
     * Enregistrement terminé et calculé.
     *
     * @property outcome calibration obtenue, ou raison de recommencer.
     */
    data class Recorded(
        val outcome: CalibrationOutcome,
    ) : GestureRecording
}

/**
 * Vérification d'une calibration (SPEC §3.4) : quelques essais du geste avec la nouvelle
 * configuration. Un essai commence au premier tap d'une séquence et finit par un geste reconnu
 * (réussite) ou par une séquence abandonnée (échec).
 *
 * @property attempts essais terminés.
 * @property successes essais réussis.
 * @property required essais à faire.
 */
data class Verification(
    val attempts: Int,
    val successes: Int,
    val required: Int,
) {
    /** Vrai quand tous les essais sont faits. */
    val isComplete: Boolean
        get() = attempts >= required
}
