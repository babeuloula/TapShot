package fr.babeuloula.tapshot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import fr.babeuloula.tapshot.domain.usecase.UnavailableGates
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Écran principal (SPEC §4.2) : dit tout de suite si le geste peut fonctionner, et règle l'essentiel :
 * interrupteur général (le même état que la tuile), nombre de taps, sensibilité, vibration, garde-fous,
 * calibration et zone de test.
 */
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        observeServiceState: ObserveServiceState,
        private val refreshServiceState: RefreshServiceState,
        observeSettings: ObserveSettings,
        private val settings: SettingsUseCases,
        unavailableGates: UnavailableGates,
    ) : ViewModel() {
        private val unavailable = unavailableGates()

        /** État de l'écran ; `null` tant que l'état du service et les réglages ne sont pas lus. */
        val uiState: StateFlow<HomeUiState?> =
            combine(observeServiceState(), observeSettings()) { service, current ->
                HomeUiState(
                    serviceState = service,
                    enabled = current.enabled,
                    tapCount = current.tapCount,
                    sensitivity = current.sensitivity,
                    enabledGates = current.enabledGates,
                    unavailableGates = unavailable,
                    hapticEnabled = current.hapticEnabled,
                    calibrated = current.calibration != null,
                    calibrationOutdated = current.calibrationOutdated,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialValue = null)

        /** Traite un événement de l'écran. */
        fun onEvent(event: HomeEvent) {
            when (event) {
                HomeEvent.Resumed -> refreshServiceState()
                is HomeEvent.ChangeEnabled -> viewModelScope.launch { settings.setEnabled(event.enabled) }
                is HomeEvent.SelectTapCount -> viewModelScope.launch { settings.setTapCount(event.tapCount) }
                is HomeEvent.SelectSensitivity -> viewModelScope.launch { settings.setSensitivity(event.sensitivity) }
                is HomeEvent.ChangeGate -> viewModelScope.launch { settings.setGateEnabled(event.gate, event.enabled) }
                is HomeEvent.ChangeHaptic -> viewModelScope.launch { settings.setHapticEnabled(event.enabled) }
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
 * @property enabledGates garde-fous activés.
 * @property unavailableGates garde-fous indisponibles sur cet appareil, faute de capteur.
 * @property hapticEnabled vibration quand le geste est reconnu.
 * @property calibrated vrai quand une calibration est enregistrée.
 * @property calibrationOutdated vrai quand elle a été faite pour l'autre nombre de taps.
 */
data class HomeUiState(
    val serviceState: ServiceState,
    val enabled: Boolean = true,
    val tapCount: TapCount = TapCount.DEFAULT,
    val sensitivity: Sensitivity = Sensitivity.DEFAULT,
    val enabledGates: Set<GateId> = GateId.entries.toSet(),
    val unavailableGates: Set<GateId> = emptySet(),
    val hapticEnabled: Boolean = true,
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

    /**
     * Active ou désactive un garde-fou, appliqué aussitôt par le service (SPEC §3.5).
     *
     * @property gate le garde-fou.
     * @property enabled vrai pour ignorer le geste dans cette situation.
     */
    data class ChangeGate(
        val gate: GateId,
        val enabled: Boolean,
    ) : HomeEvent

    /**
     * Active ou coupe la vibration du geste reconnu, appliquée aussitôt par le service (SPEC §3.6).
     *
     * @property enabled vrai pour vibrer.
     */
    data class ChangeHaptic(
        val enabled: Boolean,
    ) : HomeEvent
}

/**
 * Destinations ouvertes depuis l'écran principal.
 *
 * @property onOpenActivation parcours d'activation du service.
 * @property onOpenCalibration calibration du geste.
 * @property onOpenTestZone zone de test.
 * @property onOpenAbout « À propos et confidentialité ».
 */
data class HomeNavigation(
    val onOpenActivation: () -> Unit = {},
    val onOpenCalibration: () -> Unit = {},
    val onOpenTestZone: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
)
