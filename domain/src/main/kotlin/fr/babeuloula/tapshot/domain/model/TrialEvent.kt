package fr.babeuloula.tapshot.domain.model

/** Ce que la zone de test affiche en direct (SPEC §4.5). */
sealed interface TrialEvent {
    /**
     * Événement de la détection : tap, progression, geste reconnu ou bloqué.
     *
     * @property event l'événement.
     */
    data class Detection(
        val event: GestureEvent,
    ) : TrialEvent

    /**
     * Un point du signal de l'axe Z filtré, pour le mini graphe des outils développeur.
     *
     * @property timestampNanos horodatage du capteur.
     * @property z accélération sur Z sans gravité, en m/s².
     */
    data class Signal(
        val timestampNanos: Long,
        val z: Float,
    ) : TrialEvent
}
