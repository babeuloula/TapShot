package fr.babeuloula.tapshot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import fr.babeuloula.tapshot.domain.usecase.SetEnabled
import fr.babeuloula.tapshot.domain.usecase.SetSensitivity
import fr.babeuloula.tapshot.domain.usecase.SetTapCount
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Écran principal (SPEC §4.2) : dit tout de suite si le geste peut fonctionner, et règle l'essentiel :
 * interrupteur général (le même état que la tuile), nombre de taps, sensibilité, calibration et zone de
 * test.
 */
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        observeServiceState: ObserveServiceState,
        private val refreshServiceState: RefreshServiceState,
        observeSettings: ObserveSettings,
        private val setEnabled: SetEnabled,
        private val setTapCount: SetTapCount,
        private val setSensitivity: SetSensitivity,
    ) : ViewModel() {
        /** État de l'écran ; `null` tant que l'état du service et les réglages ne sont pas lus. */
        val uiState: StateFlow<HomeUiState?> =
            combine(observeServiceState(), observeSettings()) { service, settings ->
                HomeUiState(
                    serviceState = service,
                    enabled = settings.enabled,
                    tapCount = settings.tapCount,
                    sensitivity = settings.sensitivity,
                    calibrated = settings.calibration != null,
                    calibrationOutdated = settings.calibrationOutdated,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialValue = null)

        /** Traite un événement de l'écran. */
        fun onEvent(event: HomeEvent) {
            when (event) {
                HomeEvent.Resumed -> refreshServiceState()
                is HomeEvent.ChangeEnabled -> viewModelScope.launch { setEnabled(event.enabled) }
                is HomeEvent.SelectTapCount -> viewModelScope.launch { setTapCount(event.tapCount) }
                is HomeEvent.SelectSensitivity -> viewModelScope.launch { setSensitivity(event.sensitivity) }
            }
        }

        private companion object {
            /** Garde l'abonnement le temps d'une rotation de l'écran. */
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

/**
 * État de l'écran principal.
 *
 * @property serviceState état du service d'accessibilité.
 * @property enabled geste activé ; faux quand il est en pause.
 * @property tapCount nombre de taps du geste.
 * @property sensitivity cran de sensibilité.
 * @property calibrated vrai quand une calibration est enregistrée.
 * @property calibrationOutdated vrai quand elle a été faite pour l'autre nombre de taps.
 */
data class HomeUiState(
    val serviceState: ServiceState,
    val enabled: Boolean = true,
    val tapCount: TapCount = TapCount.DEFAULT,
    val sensitivity: Sensitivity = Sensitivity.DEFAULT,
    val calibrated: Boolean = false,
    val calibrationOutdated: Boolean = false,
) {
    /** Ce que la carte d'état annonce. */
    val status: GestureStatus
        get() =
            when {
                serviceState == ServiceState.DISABLED -> GestureStatus.SERVICE_DISABLED
                serviceState == ServiceState.STOPPED -> GestureStatus.SERVICE_STOPPED
                !enabled -> GestureStatus.PAUSED
                else -> GestureStatus.ACTIVE
            }
}

/** État du geste, du point de vue de l'utilisateur (SPEC §4.2). */
enum class GestureStatus {
    /** Le service tourne et le geste est activé. */
    ACTIVE,

    /** Le service tourne mais le geste est en pause. */
    PAUSED,

    /** Le service est activé mais Android l'a arrêté. */
    SERVICE_STOPPED,

    /** Le service est désactivé. */
    SERVICE_DISABLED,
}

/** Événements de l'écran principal. */
sealed interface HomeEvent {
    /** L'écran revient au premier plan : l'utilisateur vient peut-être d'activer le service. */
    data object Resumed : HomeEvent

    /**
     * Active le geste ou le met en pause.
     *
     * @property enabled nouvel état du geste.
     */
    data class ChangeEnabled(
        val enabled: Boolean,
    ) : HomeEvent

    /**
     * Choisit le nombre de taps du geste.
     *
     * @property tapCount nombre de taps choisi.
     */
    data class SelectTapCount(
        val tapCount: TapCount,
    ) : HomeEvent

    /**
     * Choisit le cran de sensibilité, appliqué aussitôt par le service, sans refaire la calibration.
     *
     * @property sensitivity cran choisi.
     */
    data class SelectSensitivity(
        val sensitivity: Sensitivity,
    ) : HomeEvent
}

/**
 * Destinations ouvertes depuis l'écran principal.
 *
 * @property onOpenActivation parcours d'activation du service.
 * @property onOpenCalibration calibration du geste.
 * @property onOpenTestZone zone de test.
 */
data class HomeNavigation(
    val onOpenActivation: () -> Unit = {},
    val onOpenCalibration: () -> Unit = {},
    val onOpenTestZone: () -> Unit = {},
)
