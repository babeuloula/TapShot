package fr.babeuloula.tapshot.domain.model

/**
 * Ce que la détection produit, dans l'ordre où cela arrive (SPEC §4.5, §5.2). La zone de test les
 * affiche tous ; le service n'agit que sur [GestureDetected].
 */
sealed interface GestureEvent {
    /** Horodatage du capteur, en nanosecondes monotones. */
    val timestampNanos: Long

    /**
     * Un choc a passé tous les critères d'un tap (SPEC §3.2).
     *
     * @property amplitude amplitude du pic sur l'axe Z filtré, en m/s².
     */
    data class TapCandidate(
        override val timestampNanos: Long,
        val amplitude: Float,
    ) : GestureEvent

    /**
     * La séquence avance (1/3, 2/3…) ou repart de zéro ([count] = 0) quand le tap suivant n'est pas
     * venu à temps.
     *
     * @property count taps de la séquence en cours.
     * @property tapCount nombre de taps attendus.
     */
    data class SequenceProgress(
        override val timestampNanos: Long,
        val count: Int,
        val tapCount: TapCount,
    ) : GestureEvent

    /** Le geste est reconnu et aucun garde-fou ne le bloque. */
    data class GestureDetected(
        override val timestampNanos: Long,
    ) : GestureEvent

    /**
     * Le geste est reconnu mais un garde-fou le bloque : aucune action.
     *
     * @property gate garde-fou responsable.
     */
    data class GestureBlocked(
        override val timestampNanos: Long,
        val gate: GateId,
    ) : GestureEvent
}
