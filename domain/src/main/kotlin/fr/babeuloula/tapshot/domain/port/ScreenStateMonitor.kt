package fr.babeuloula.tapshot.domain.port

import kotlinx.coroutines.flow.Flow

/** État de l'écran : les capteurs ne sont écoutés que lorsqu'il est allumé (SPEC §3.5). */
fun interface ScreenStateMonitor {
    /** Vrai tant que l'écran est allumé ; émet l'état courant puis chaque changement. */
    fun isScreenOn(): Flow<Boolean>
}
