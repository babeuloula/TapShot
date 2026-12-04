package fr.babeuloula.tapshot.domain.gate

import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Posture
import fr.babeuloula.tapshot.domain.model.SensorType

/**
 * Garde-fou évalué au moment où le geste est reconnu (SPEC §3.5) : s'il bloque, le geste devient
 * [fr.babeuloula.tapshot.domain.model.GestureEvent.GestureBlocked] et aucune action n'a lieu.
 */
interface GestureGate {
    /** Identifiant du garde-fou, celui des réglages. */
    val id: GateId

    /**
     * Capteurs sans lesquels ce garde-fou ne peut rien voir : sur un appareil qui ne les a pas, il est
     * indisponible (SPEC §3.5). Aucun par défaut.
     */
    val requiredSensors: Set<SensorType>
        get() = emptySet()

    /** Vrai si le geste doit être ignoré dans la situation [context]. */
    fun blocks(context: GateContext): Boolean
}

/**
 * Ce que les garde-fous savent au moment du geste.
 *
 * @property device état fourni par Android (appel, verrouillage).
 * @property posture position du téléphone, lue dans le flux des capteurs (ADR 0007).
 */
data class GateContext(
    val device: DeviceState,
    val posture: Posture,
)
