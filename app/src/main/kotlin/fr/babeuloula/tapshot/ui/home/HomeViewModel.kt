package fr.babeuloula.tapshot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Accueil : dit tout de suite si le geste peut fonctionner (SPEC §4.2, §5.5). */
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        observeServiceState: ObserveServiceState,
        private val refreshServiceState: RefreshServiceState,
    ) : ViewModel() {
        /** État de l'écran ; `null` tant que l'état du service n'est pas lu. */
        val uiState: StateFlow<HomeUiState?> =
            observeServiceState()
                .map(::HomeUiState)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialValue = null)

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
 */
data class HomeUiState(
    val serviceState: ServiceState,
)

/** Événements de l'accueil. */
sealed interface HomeEvent {
    /** L'écran revient au premier plan : l'utilisateur vient peut-être d'activer le service. */
    data object Resumed : HomeEvent
}
