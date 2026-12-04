package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.gate.GateContext
import fr.babeuloula.tapshot.domain.gate.GestureGate
import fr.babeuloula.tapshot.domain.model.GateId

/**
 * Garde-fou simulé.
 *
 * @property id garde-fou imité.
 * @property blocking vrai pour bloquer tous les gestes.
 */
class FakeGestureGate(
    override val id: GateId,
    var blocking: Boolean = false,
) : GestureGate {
    /** Contextes reçus, dans l'ordre. */
    val contexts: MutableList<GateContext> = mutableListOf()

    override fun blocks(context: GateContext): Boolean {
        contexts += context
        return blocking
    }
}
