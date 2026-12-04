package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.port.GestureAction
import fr.babeuloula.tapshot.domain.port.HapticFeedback

/**
 * Réponse au geste reconnu (SPEC §3.6) : la vibration, si elle est activée, **puis** l'action, pour
 * que l'utilisateur sente le geste reconnu avant que la capture ne fige l'écran.
 */
class GestureResponse(
    private val hapticFeedback: HapticFeedback,
    private val gestureAction: GestureAction,
) {
    /**
     * Répond à un geste reconnu ; renvoie le succès de l'action. Un refus du système (service
     * déconnecté, écran protégé) n'interrompt rien : le geste suivant sera traité normalement.
     */
    suspend fun respond(withVibration: Boolean): Boolean {
        if (withVibration) hapticFeedback.gestureRecognized()
        return gestureAction.perform()
    }
}
