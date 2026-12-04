package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.port.DeviceStateProvider

/**
 * État du téléphone simulé : ni appel, ni écran verrouillé par défaut.
 *
 * @property state état renvoyé, que le test change à la main.
 */
class FakeDeviceStateProvider(
    var state: DeviceState = DeviceState(isInCall = false, isLocked = false),
) : DeviceStateProvider {
    /** Nombre de lectures de l'état : il ne doit être lu qu'au moment d'un geste. */
    var reads: Int = 0
        private set

    override fun current(): DeviceState {
        reads++
        return state
    }
}
