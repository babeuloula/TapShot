package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/** État du service d'accessibilité, émis à chaque changement réel (SPEC §5.5). */
class ObserveServiceState(
    private val repository: ServiceStatusRepository,
) {
    /** État actuel puis chacun de ses changements. */
    operator fun invoke(): Flow<ServiceState> = repository.observeState().distinctUntilChanged()
}

/** Relit l'état du service, au retour dans l'application (l'utilisateur vient peut-être de l'activer). */
class RefreshServiceState(
    private val repository: ServiceStatusRepository,
) {
    /** Demande une nouvelle lecture. */
    operator fun invoke() = repository.refresh()
}
