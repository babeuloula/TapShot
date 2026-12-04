package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.port.ScreenStateMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Écran simulé, allumé par défaut.
 *
 * @param screenOn état initial de l'écran.
 */
class FakeScreenStateMonitor(
    screenOn: Boolean = true,
) : ScreenStateMonitor {
    /** État courant, que le test change à la main. */
    val screenOn: MutableStateFlow<Boolean> = MutableStateFlow(screenOn)

    override fun isScreenOn(): Flow<Boolean> = screenOn
}
