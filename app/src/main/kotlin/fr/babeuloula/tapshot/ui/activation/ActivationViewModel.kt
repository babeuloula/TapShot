package fr.babeuloula.tapshot.ui.activation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.usecase.CompleteOnboarding
import fr.babeuloula.tapshot.domain.usecase.IsExemptFromBatteryOptimization
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Parcours d'activation (SPEC §4.1) : explique, ouvre les réglages d'accessibilité, et note que le
 * parcours a abouti dès que le service tourne. Si TapShot est alors encore soumis à l'optimisation de
 * la batterie, une étape facultative propose de l'en exclure (ADR 0021) ; sinon, retour direct à
 * l'accueil.
 */
@HiltViewModel
class ActivationViewModel
    @Inject
    constructor(
        observeServiceState: ObserveServiceState,
        private val refreshServiceState: RefreshServiceState,
        private val completeOnboarding: CompleteOnboarding,
        private val isExemptFromBatteryOptimization: IsExemptFromBatteryOptimization,
    ) : ViewModel() {
        private val state = MutableStateFlow(ActivationUiState())
        private val effects = Channel<ActivationEffect>(Channel.BUFFERED)

        /** État de l'écran. */
        val uiState: StateFlow<ActivationUiState> = state.asStateFlow()

        /** Effets ponctuels, lus une fois par l'écran. */
        val uiEffects: Flow<ActivationEffect> = effects.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeServiceState().collect { service -> state.update { it.copy(serviceState = service) } }
            }
            viewModelScope.launch {
                observeServiceState().first { it == ServiceState.RUNNING }
                completeOnboarding()
                if (isExemptFromBatteryOptimization()) {
                    effects.send(ActivationEffect.Activated)
                } else {
                    state.update { it.copy(step = ActivationStep.BATTERY, batteryExempt = false) }
                }
            }
        }

        /** Traite une action de l'utilisateur ou du cycle de vie. */
        fun onEvent(event: ActivationEvent) {
            when (event) {
                ActivationEvent.OpenAccessibilitySettings -> effects.trySend(ActivationEffect.OpenAccessibilitySettings)
                ActivationEvent.OpenAppDetails -> effects.trySend(ActivationEffect.OpenAppDetails)
                ActivationEvent.OpenBatterySettings -> effects.trySend(ActivationEffect.OpenBatterySettings)
                ActivationEvent.LeaveBatteryStep -> effects.trySend(ActivationEffect.Activated)
                ActivationEvent.Resumed -> onResumed()
            }
        }

        private fun onResumed() {
            refreshServiceState()
            if (state.value.step == ActivationStep.BATTERY) {
                state.update { it.copy(batteryExempt = isExemptFromBatteryOptimization()) }
            }
        }
    }

/**
 * État du parcours d'activation.
 *
 * @property serviceState état du service ; `null` tant qu'il n'est pas lu.
 * @property step étape affichée.
 * @property batteryExempt vrai quand TapShot est exclu de l'optimisation de la batterie, relu à chaque
 * retour dans l'application pendant l'étape [ActivationStep.BATTERY].
 */
data class ActivationUiState(
    val serviceState: ServiceState? = null,
    val step: ActivationStep = ActivationStep.SERVICE,
    val batteryExempt: Boolean = false,
)

/** Étapes du parcours d'activation. */
enum class ActivationStep {
    /** Activer le service d'accessibilité. */
    SERVICE,

    /** Facultatif : exclure TapShot de l'optimisation de la batterie. */
    BATTERY,
}

/** Actions sur le parcours d'activation. */
sealed interface ActivationEvent {
    /** Ouvrir les réglages d'accessibilité d'Android. */
    data object OpenAccessibilitySettings : ActivationEvent

    /** Ouvrir la fiche de TapShot dans les réglages, pour autoriser les paramètres restreints. */
    data object OpenAppDetails : ActivationEvent

    /** Ouvrir la liste des optimisations de la batterie d'Android. */
    data object OpenBatterySettings : ActivationEvent

    /** Quitter l'étape de la batterie, qu'elle soit faite ou passée. */
    data object LeaveBatteryStep : ActivationEvent

    /** L'écran revient au premier plan : l'utilisateur revient peut-être des réglages. */
    data object Resumed : ActivationEvent
}

/** Effets ponctuels du parcours d'activation. */
sealed interface ActivationEffect {
    /** Ouvrir les réglages d'accessibilité d'Android. */
    data object OpenAccessibilitySettings : ActivationEffect

    /** Ouvrir la fiche de TapShot dans les réglages. */
    data object OpenAppDetails : ActivationEffect

    /** Ouvrir la liste des optimisations de la batterie d'Android. */
    data object OpenBatterySettings : ActivationEffect

    /** Le parcours est fini : retour à l'accueil. */
    data object Activated : ActivationEffect
}
