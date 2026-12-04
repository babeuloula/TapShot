package fr.babeuloula.tapshot.domain.port

import fr.babeuloula.tapshot.domain.model.ServiceState
import kotlinx.coroutines.flow.Flow

/** État du service d'accessibilité, tel que l'application peut le connaître (SPEC §5.5). */
interface ServiceStatusRepository {
    /** État actuel, puis chacun de ses changements. */
    fun observeState(): Flow<ServiceState>

    /** Relit l'état auprès d'Android, par exemple au retour dans l'application. */
    fun refresh()
}
