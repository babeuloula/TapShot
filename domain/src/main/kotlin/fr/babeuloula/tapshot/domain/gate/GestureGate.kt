package fr.babeuloula.tapshot.domain.gate

import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId

/**
 * Garde-fou évalué au moment où le geste est reconnu (SPEC §3.5) : s'il bloque, le geste devient
 * [fr.babeuloula.tapshot.domain.model.GestureEvent.GestureBlocked] et aucune action n'a lieu.
 */
interface GestureGate {
    /** Identifiant du garde-fou, celui des réglages. */
    val id: GateId

    /** Vrai si le geste doit être ignoré dans la situation [context]. */
    fun blocks(context: GateContext): Boolean
}

/**
 * Ce que les garde-fous savent au moment du geste.
 *
 * @property device état fourni par Android (appel, verrouillage).
 */
data class GateContext(
    val device: DeviceState,
)
