package fr.babeuloula.tapshot.domain.gate

import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.SensorType

/** Ignore le geste pendant un appel ou une sonnerie (SPEC §3.5, §16). */
class InCallGate : GestureGate {
    override val id: GateId = GateId.IN_CALL

    override fun blocks(context: GateContext): Boolean = context.device.isInCall
}

/**
 * Ignore le geste quand le téléphone est en poche : le capteur de proximité voit un objet proche
 * (SPEC §3.5). Sans capteur de proximité, ce garde-fou ne bloque jamais (indisponible).
 */
class PocketGate : GestureGate {
    override val id: GateId = GateId.POCKET

    override val requiredSensors: Set<SensorType> = setOf(SensorType.PROXIMITY)

    override fun blocks(context: GateContext): Boolean = context.posture.proximityNear == true
}

/**
 * Ignore le geste quand le téléphone est posé à plat et immobile : on tape sur la table, pas sur
 * le téléphone (SPEC §3.5). Toujours disponible : sans gyroscope, l'immobilité se lit sur
 * l'accéléromètre seul (ADR 0014).
 */
class FlatGate : GestureGate {
    override val id: GateId = GateId.FLAT

    override fun blocks(context: GateContext): Boolean = context.posture.isLyingFlat
}

/** Ignore le geste quand l'écran de verrouillage est affiché (SPEC §16). */
class LockScreenGate : GestureGate {
    override val id: GateId = GateId.LOCK_SCREEN

    override fun blocks(context: GateContext): Boolean = context.device.isLocked
}

/** Tous les garde-fous de l'application, un par [GateId]. */
fun allGates(): Set<GestureGate> = setOf(InCallGate(), PocketGate(), FlatGate(), LockScreenGate())
