package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.port.GestureAction
import fr.babeuloula.tapshot.domain.port.HapticFeedback
import fr.babeuloula.tapshot.domain.port.TestMode
import kotlinx.coroutines.flow.first

/**
 * Réponse au geste reconnu (SPEC §3.6) : la vibration, si elle est activée, **puis** l'action, pour
 * que l'utilisateur sente le geste reconnu avant que la capture ne fige l'écran. En mode test
 * (calibration, zone de test, SPEC §4.3, §4.5), aucune réponse : l'écran ouvert montre le geste.
 */
class GestureResponse(
    private val hapticFeedback: HapticFeedback,
    private val gestureAction: GestureAction,
    private val testMode: TestMode,
) {
    /**
     * Répond à un geste reconnu ; renvoie le succès de l'action, faux en mode test. Un refus du système
     * (service déconnecté, écran protégé) n'interrompt rien : le geste suivant sera traité normalement.
     * Le mode test est lu au moment du geste : le basculer ne relance pas la détection.
     */
    suspend fun respond(withVibration: Boolean): Boolean {
        if (testMode.isActive().first()) return false
        if (withVibration) hapticFeedback.gestureRecognized()
        return gestureAction.perform()
    }
}
