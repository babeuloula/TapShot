package fr.babeuloula.tapshot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Accueil : dit tout de suite si le geste peut fonctionner (SPEC §4.2, §5.5). */
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        observeServiceState: ObserveServiceState,
        private val refreshServiceState: RefreshServiceState,
        observeSettings: ObserveSettings,
    ) : ViewModel() {
        /** État de l'écran ; `null` tant que l'état du service et les réglages ne sont pas lus. */
        val uiState: StateFlow<HomeUiState?> =
            combine(observeServiceState(), observeSettings()) { service, settings ->
                HomeUiState(
                    serviceState = service,
                    tapCount = settings.tapCount,
                    calibrated = settings.calibration != null,
                    calibrationOutdated = settings.calibrationOutdated,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialValue = null)

        /** Traite un événement de l'écran. */
        fun onEvent(event: HomeEvent) {
            when (event) {
                HomeEvent.Resumed -> refreshServiceState()
            }
        }

        private companion object {
            /** Garde l'abonnement le temps d'une rotation de l'écran. */
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

/**
 * État de l'accueil.
 *
 * @property serviceState état du service d'accessibilité.
 * @property tapCount nombre de taps du geste.
 * @property calibrated vrai quand une calibration est enregistrée.
 * @property calibrationOutdated vrai quand elle a été faite pour l'autre nombre de taps.
 */
data class HomeUiState(
    val serviceState: ServiceState,
    val tapCount: TapCount = TapCount.DEFAULT,
    val calibrated: Boolean = false,
    val calibrationOutdated: Boolean = false,
)

/** Événements de l'accueil. */
sealed interface HomeEvent {
    /** L'écran revient au premier plan : l'utilisateur vient peut-être d'activer le service. */
    data object Resumed : HomeEvent
}
