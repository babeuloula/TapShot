package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.model.TileState
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/** État de la tuile des réglages rapides, suivi en direct (SPEC §4, point 5). */
class ObserveTileState(
    private val serviceStatus: ServiceStatusRepository,
    private val settings: SettingsRepository,
) {
    /** État actuel puis chacun de ses changements. */
    operator fun invoke(): Flow<TileState> =
        combine(serviceStatus.observeState(), settings.observeSettings()) { service, current ->
            TileState.of(service, current.enabled)
        }.distinctUntilChanged()
}

/** Met le geste en pause ou le réactive, comme l'interrupteur général (SPEC §4.2 et §4, point 5). */
class ToggleEnabled(
    private val settings: SettingsRepository,
) {
    /** Inverse l'état enregistré du geste. */
    suspend operator fun invoke() {
        settings.setEnabled(!settings.observeSettings().first().enabled)
    }
}
