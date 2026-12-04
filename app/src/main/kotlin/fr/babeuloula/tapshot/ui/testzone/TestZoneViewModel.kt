package fr.babeuloula.tapshot.ui.testzone

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.DeveloperOptions
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.TrialEvent
import fr.babeuloula.tapshot.domain.usecase.HoldTestMode
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.TryGesture
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Zone de test (SPEC §4.5) : montre en direct chaque tap, la progression de la séquence, le geste
 * reconnu ou le garde-fou qui l'a bloqué. Tant que l'écran est au premier plan, le service est en mode
 * test et la détection de l'écran tourne ; elle s'arrête dès qu'il le quitte.
 */
@HiltViewModel
class TestZoneViewModel
    @Inject
    constructor(
        observeSettings: ObserveSettings,
        private val tryGesture: TryGesture,
        private val holdTestMode: HoldTestMode,
        private val developerOptions: DeveloperOptions,
    ) : ViewModel() {
        private val state = MutableStateFlow(TestZoneUiState(showSignal = developerOptions.signalGraph))
        private val signal = ArrayDeque<Float>(SIGNAL_POINTS)
        private var session: Job? = null

        /** État de l'écran. */
        val uiState: StateFlow<TestZoneUiState> = state.asStateFlow()

        init {
            viewModelScope.launch {
                observeSettings().collect { settings -> state.update { it.copy(tapCount = settings.tapCount) } }
            }
        }

        /** Traite un événement du cycle de vie de l'écran. */
        fun onEvent(event: TestZoneEvent) {
            when (event) {
                TestZoneEvent.Started -> start()
                TestZoneEvent.Stopped -> stop()
            }
        }

        private fun start() {
            if (session != null) return
            session =
                viewModelScope.launch {
                    launch { holdTestMode() }
                    tryGesture(withSignal = developerOptions.signalGraph).collect(::onDetection)
                }
        }

        private fun stop() {
            session?.cancel()
            session = null
            state.update { it.copy(progress = 0) }
        }

        private fun onDetection(event: TrialEvent) {
            when (event) {
                is TrialEvent.Detection -> onGestureEvent(event.event)
                is TrialEvent.Signal -> onSignal(event.z)
            }
        }

        private fun onGestureEvent(event: GestureEvent) {
            when (event) {
                is GestureEvent.TapCandidate -> {
                    Unit
                }

                is GestureEvent.SequenceProgress -> {
                    state.update {
                        when (event.count) {
                            0 -> it.copy(progress = 0, outcome = TestZoneOutcome.Abandoned)
                            1 -> it.copy(progress = 1, outcome = null)
                            else -> it.copy(progress = event.count)
                        }
                    }
                }

                is GestureEvent.GestureDetected -> {
                    state.update { it.copy(outcome = TestZoneOutcome.Recognized, recognized = it.recognized + 1) }
                }

                is GestureEvent.GestureBlocked -> {
                    state.update { it.copy(outcome = TestZoneOutcome.Blocked(event.gate)) }
                }
            }
        }

        private fun onSignal(z: Float) {
            if (signal.size == SIGNAL_POINTS) signal.removeFirst()
            signal.addLast(z)
            if (signal.size % SIGNAL_REFRESH == 0) state.update { it.copy(signal = signal.toList()) }
        }

        private companion object {
            /** Deux secondes de signal à 200 Hz. */
            const val SIGNAL_POINTS = 400

            /** Le graphe se redessine tous les [SIGNAL_REFRESH] points (20 fois par seconde). */
            const val SIGNAL_REFRESH = 10
        }
    }

/**
 * État de la zone de test.
 *
 * @property tapCount nombre de taps du geste.
 * @property progress taps de la séquence en cours : autant de points allumés.
 * @property outcome issue de la dernière séquence, effacée au premier tap de la suivante.
 * @property recognized gestes reconnus depuis l'ouverture de l'écran.
 * @property showSignal vrai quand le mini graphe du signal Z est affiché (debug).
 * @property signal dernières valeurs du signal Z filtré, en m/s².
 */
data class TestZoneUiState(
    val tapCount: TapCount = TapCount.DEFAULT,
    val progress: Int = 0,
    val outcome: TestZoneOutcome? = null,
    val recognized: Int = 0,
    val showSignal: Boolean = false,
    val signal: List<Float> = emptyList(),
)

/** Issue d'une séquence dans la zone de test. */
sealed interface TestZoneOutcome {
    /** Le geste est reconnu : le service aurait pris une capture. */
    data object Recognized : TestZoneOutcome

    /**
     * Le geste est reconnu mais un garde-fou l'a bloqué.
     *
     * @property gate le garde-fou.
     */
    data class Blocked(
        val gate: GateId,
    ) : TestZoneOutcome

    /** La séquence a été abandonnée : le tap suivant est arrivé trop tard. */
    data object Abandoned : TestZoneOutcome
}

/** Événements du cycle de vie de la zone de test. */
sealed interface TestZoneEvent {
    /** L'écran passe au premier plan : mode test et détection. */
    data object Started : TestZoneEvent

    /** L'écran quitte le premier plan : tout s'arrête. */
    data object Stopped : TestZoneEvent
}
