package fr.babeuloula.tapshot.domain.model

/** Issue d'une calibration (SPEC §3.4) : un résultat à enregistrer, ou la raison de recommencer. */
sealed interface CalibrationOutcome {
    /**
     * Assez de gestes ont été reconnus : [result] peut être vérifié puis enregistré.
     *
     * @property result valeurs calibrées.
     */
    data class Calibrated(
        val result: CalibrationResult,
    ) : CalibrationOutcome

    /**
     * Trop peu de gestes complets ont été reconnus pour calibrer : il faut recommencer.
     *
     * @property found gestes complets reconnus (exactement le nombre de taps configuré).
     * @property required minimum de gestes complets.
     */
    data class NotEnoughGestures(
        val found: Int,
        val required: Int,
    ) : CalibrationOutcome
}
