package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * État du service simulé.
 *
 * @param state état initial.
 */
class FakeServiceStatusRepository(
    state: ServiceState = ServiceState.DISABLED,
) : ServiceStatusRepository {
    /** État courant, que le test change à la main. */
    val state: MutableStateFlow<ServiceState> = MutableStateFlow(state)

    /** Nombre de relectures demandées. */
    var refreshes: Int = 0
        private set

    override fun observeState(): Flow<ServiceState> = state

    override fun refresh() {
        refreshes++
    }
}
