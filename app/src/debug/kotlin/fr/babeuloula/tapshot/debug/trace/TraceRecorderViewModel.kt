package fr.babeuloula.tapshot.debug.trace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.debug.replay.SwitchableSensorStream
import fr.babeuloula.tapshot.di.SensorStreamModule
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTrace
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceScenario
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.port.SensorStream
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Named

/**
 * Enregistreur de traces (SPEC §10, niveau 2, debug seulement) : écoute les vrais capteurs pendant
 * l'enregistrement, puis range la trace étiquetée en CSV, prête à être partagée. Il peut aussi
 * rejouer une trace rangée dans la détection, à la place des capteurs (SPEC §5.6).
 */
@HiltViewModel
class TraceRecorderViewModel
    @Inject
    constructor(
        @param:Named(SensorStreamModule.DEVICE_SENSORS) private val sensorStream: SensorStream,
        private val store: TraceFileStore,
        private val replay: SwitchableSensorStream,
        @param:Named(DEVICE) private val device: String,
    ) : ViewModel() {
        private val state = MutableStateFlow(TraceRecorderUiState())
        private val effects = Channel<TraceRecorderEffect>(Channel.BUFFERED)
        private val samples = mutableListOf<SensorSample>()
        private var recording: Job? = null
        private var lastTrace: File? = null

        /** État de l'écran. */
        val uiState: StateFlow<TraceRecorderUiState> = state.asStateFlow()

        /** Effets ponctuels, lus une fois par l'écran. */
        val uiEffects: Flow<TraceRecorderEffect> = effects.receiveAsFlow()

        init {
            viewModelScope.launch { refreshTraces() }
            viewModelScope.launch {
                replay.replaying.collect { current ->
                    state.update { it.copy(replaying = current?.name) }
                }
            }
        }

        /** Traite une action de l'utilisateur. */
        fun onEvent(event: TraceRecorderEvent) {
            when (event) {
                is TraceRecorderEvent.SelectScenario -> {
                    state.update {
                        it.copy(
                            scenario = event.scenario,
                            expectedGestures = event.scenario.gesturesByDefault,
                        )
                    }
                }

                is TraceRecorderEvent.ChangeExpectedGestures -> {
                    state.update { it.copy(expectedGestures = event.count.coerceAtLeast(0)) }
                }

                TraceRecorderEvent.Start -> {
                    start()
                }

                TraceRecorderEvent.Stop -> {
                    stop()
                }

                TraceRecorderEvent.Share -> {
                    lastTrace?.let { effects.trySend(TraceRecorderEffect.ShareTrace(it)) }
                }

                is TraceRecorderEvent.Replay -> {
                    startReplay(event.name)
                }

                TraceRecorderEvent.StopReplay -> {
                    replay.useDevice()
                }
            }
        }

        private fun startReplay(name: String) {
            viewModelScope.launch { replay.replay(name, store.load(name)) }
        }

        private suspend fun refreshTraces() {
            val names = store.list()
            state.update { it.copy(traces = names) }
        }

        private fun start() {
            if (recording != null) return
            samples.clear()
            state.update { it.copy(isRecording = true, sampleCount = 0, savedTrace = null) }
            recording =
                viewModelScope.launch {
                    sensorStream.samples().collect { sample ->
                        samples += sample
                        if (samples.size % COUNT_REFRESH == 0) state.update { it.copy(sampleCount = samples.size) }
                    }
                }
        }

        private fun stop() {
            val job = recording ?: return
            recording = null
            viewModelScope.launch {
                job.cancel()
                job.join()
                val current = state.value
                val trace =
                    SensorTrace(
                        current.scenario,
                        current.scenario.tapCount,
                        current.expectedGestures,
                        device,
                        samples.toList(),
                    )
                val file = store.save(trace)
                lastTrace = file
                state.update { it.copy(isRecording = false, sampleCount = samples.size, savedTrace = file.name) }
                refreshTraces()
            }
        }

        /** Qualificateurs Hilt. */
        companion object {
            /** Description de l'appareil, écrite dans l'en-tête des traces. */
            const val DEVICE: String = "traceDevice"

            /** Le compteur affiché se met à jour tous les [COUNT_REFRESH] échantillons. */
            private const val COUNT_REFRESH = 200
        }
    }

/**
 * État de l'enregistreur.
 *
 * @property scenario scénario choisi.
 * @property expectedGestures gestes que la trace doit contenir.
 * @property isRecording vrai pendant l'enregistrement.
 * @property sampleCount échantillons reçus.
 * @property savedTrace nom du dernier fichier enregistré, prêt à être partagé.
 * @property traces traces rangées, la plus récente d'abord.
 * @property replaying trace rejouée dans la détection, `null` pour les vrais capteurs.
 */
data class TraceRecorderUiState(
    val scenario: TraceScenario = TraceScenario.THREE_TAPS,
    val expectedGestures: Int = TraceScenario.THREE_TAPS.gesturesByDefault,
    val isRecording: Boolean = false,
    val sampleCount: Int = 0,
    val savedTrace: String? = null,
    val traces: List<String> = emptyList(),
    val replaying: String? = null,
)

/** Actions de l'utilisateur sur l'enregistreur. */
sealed interface TraceRecorderEvent {
    /** Choisit le scénario, et le nombre de gestes attendus qui va avec. */
    data class SelectScenario(
        val scenario: TraceScenario,
    ) : TraceRecorderEvent

    /** Change le nombre de gestes attendus. */
    data class ChangeExpectedGestures(
        val count: Int,
    ) : TraceRecorderEvent

    /** Démarre l'enregistrement. */
    data object Start : TraceRecorderEvent

    /** Arrête l'enregistrement et range la trace. */
    data object Stop : TraceRecorderEvent

    /** Partage la dernière trace rangée. */
    data object Share : TraceRecorderEvent

    /** Rejoue la trace rangée [name] dans la détection. */
    data class Replay(
        val name: String,
    ) : TraceRecorderEvent

    /** Revient aux vrais capteurs. */
    data object StopReplay : TraceRecorderEvent
}

/** Effets ponctuels de l'enregistreur. */
sealed interface TraceRecorderEffect {
    /** Ouvrir la feuille de partage sur [file]. */
    data class ShareTrace(
        val file: File,
    ) : TraceRecorderEffect
}
