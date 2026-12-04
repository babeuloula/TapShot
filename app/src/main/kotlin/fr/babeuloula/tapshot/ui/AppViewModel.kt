package fr.babeuloula.tapshot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.ui.navigation.ActivationDestination
import fr.babeuloula.tapshot.ui.navigation.HomeDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Choisit le premier écran, une seule fois au lancement (SPEC §4.1) : l'activation au premier
 * lancement, tant que le service n'a jamais tourné ; sinon l'accueil, qui signale lui-même un
 * service désactivé ou arrêté.
 */
@HiltViewModel
class AppViewModel
    @Inject
    constructor(
        observeSettings: ObserveSettings,
        observeServiceState: ObserveServiceState,
    ) : ViewModel() {
        private val start = MutableStateFlow<Any?>(null)

        /** Premier écran, `null` tant que les réglages et l'état du service ne sont pas lus. */
        val startDestination: StateFlow<Any?> = start.asStateFlow()

        init {
            viewModelScope.launch {
                start.value =
                    combine(observeSettings(), observeServiceState()) { settings, service ->
                        if (settings.onboardingDone ||
                            service == ServiceState.RUNNING
                        ) {
                            HomeDestination
                        } else {
                            ActivationDestination
                        }
                    }.first()
            }
        }
    }
