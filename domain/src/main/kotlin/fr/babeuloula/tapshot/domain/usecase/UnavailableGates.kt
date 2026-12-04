package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.gate.GestureGate
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.port.SensorStream

/**
 * Garde-fous indisponibles sur cet appareil, faute d'un capteur dont ils ont besoin (SPEC §3.5, §4.2) :
 * les réglages les montrent « indisponibles sur cet appareil ».
 */
class UnavailableGates(
    private val gates: Set<GestureGate>,
    private val sensorStream: SensorStream,
) {
    /** Lus une fois : les capteurs d'un appareil ne changent pas. */
    operator fun invoke(): Set<GateId> {
        val sensors = sensorStream.availableSensors()
        return gates.filterNot { sensors.containsAll(it.requiredSensors) }.map { it.id }.toSet()
    }
}
