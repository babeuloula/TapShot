package fr.babeuloula.tapshot.domain.gate

import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Posture
import fr.babeuloula.tapshot.domain.port.DeviceStateProvider

/**
 * Décide si un geste reconnu doit être ignoré (SPEC §3.5) : évalue, au moment du geste et dans
 * l'ordre de [GateId], les garde-fous activés dans les réglages.
 *
 * @param gates tous les garde-fous connus.
 * @param deviceState état du téléphone, lu seulement quand il y a au moins un garde-fou à évaluer.
 */
class GateKeeper(
    private val gates: Set<GestureGate>,
    private val deviceState: DeviceStateProvider,
) {
    /**
     * Premier garde-fou activé ([enabled]) qui bloque le geste, ou `null` si le geste passe.
     *
     * @param posture position du téléphone au moment du geste.
     */
    fun blockingGate(
        enabled: Set<GateId>,
        posture: Posture,
    ): GateId? {
        val active = gates.filter { it.id in enabled }.sortedBy { it.id }
        if (active.isEmpty()) return null
        val context = GateContext(deviceState.current(), posture)
        return active.firstOrNull { it.blocks(context) }?.id
    }
}
