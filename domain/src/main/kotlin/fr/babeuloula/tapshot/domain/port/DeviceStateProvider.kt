package fr.babeuloula.tapshot.domain.port

import fr.babeuloula.tapshot.domain.model.DeviceState

/** État du téléphone que seul Android connaît, lu au moment où le geste est reconnu (SPEC §3.5). */
fun interface DeviceStateProvider {
    /** Instantané de l'état du téléphone, sans permission (ADR 0007). */
    fun current(): DeviceState
}
