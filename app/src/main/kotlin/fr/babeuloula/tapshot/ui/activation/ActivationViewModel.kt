package fr.babeuloula.tapshot.ui.activation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.usecase.CompleteOnboarding
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Parcours d'activation (SPEC §4.1) : explique, ouvre les réglages d'accessibilité, puis repart vers
 * l'accueil tout seul dès que le service tourne, en notant que le parcours a abouti.
 */
@HiltViewModel
class ActivationViewModel
    @Inject
    constructor(
        observeServiceState: ObserveServiceState,
        private val refreshServiceState: RefreshServiceState,
        private val completeOnboarding: CompleteOnboarding,
    ) : ViewModel() {
        private val state = MutableStateFlow(ActivationUiState())
        private val effects = Channel<ActivationEffect>(Channel.BUFFERED)

        /** État de l'écran. */
        val uiState: StateFlow<ActivationUiState> = state.asStateFlow()

        /** Effets ponctuels, lus une fois par l'écran. */
        val uiEffects: Flow<ActivationEffect> = effects.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeServiceState().collect { service -> state.value = state.value.copy(serviceState = service) }
            }
            viewModelScope.launch {
                observeServiceState().first { it == ServiceState.RUNNING }
                completeOnboarding()
                effects.send(ActivationEffect.Activated)
            }
        }

        /** Traite une action de l'utilisateur ou du cycle de vie. */
        fun onEvent(event: ActivationEvent) {
            when (event) {
                ActivationEvent.OpenAccessibilitySettings -> effects.trySend(ActivationEffect.OpenAccessibilitySettings)
                ActivationEvent.OpenAppDetails -> effects.trySend(ActivationEffect.OpenAppDetails)
                ActivationEvent.Resumed -> refreshServiceState()
            }
        }
    }

/**
 * État du parcours d'activation.
 *
 * @property serviceState état du service ; `null` tant qu'il n'est pas lu.
 */
data class ActivationUiState(
    val serviceState: ServiceState? = null,
)

/** Actions sur le parcours d'activation. */
sealed interface ActivationEvent {
    /** Ouvrir les réglages d'accessibilité d'Android. */
    data object OpenAccessibilitySettings : ActivationEvent

    /** Ouvrir la fiche de TapShot dans les réglages, pour autoriser les paramètres restreints. */
    data object OpenAppDetails : ActivationEvent

    /** L'écran revient au premier plan : l'utilisateur revient peut-être des réglages. */
    data object Resumed : ActivationEvent
}

/** Effets ponctuels du parcours d'activation. */
sealed interface ActivationEffect {
    /** Ouvrir les réglages d'accessibilité d'Android. */
    data object OpenAccessibilitySettings : ActivationEffect

    /** Ouvrir la fiche de TapShot dans les réglages. */
    data object OpenAppDetails : ActivationEffect

    /** Le service tourne : retour à l'accueil. */
    data object Activated : ActivationEffect
}
