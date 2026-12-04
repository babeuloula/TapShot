package fr.babeuloula.tapshot.ui.calibration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.domain.model.CalibrationOutcome
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GestureRecording
import fr.babeuloula.tapshot.domain.model.NoiseMeasurement
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.Verification
import fr.babeuloula.tapshot.domain.service.CalibrationCalculator
import fr.babeuloula.tapshot.domain.usecase.HoldTestMode
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RunCalibration
import fr.babeuloula.tapshot.domain.usecase.SaveCalibration
import kotlinx.coroutines.Job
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
 * Parcours de calibration (SPEC §3.4, §4.3) : téléphone immobile, gestes comptés en direct, résultat,
 * puis vérification avant d'enregistrer. Tant que l'écran est au premier plan, le service est en mode
 * test : il ne prend pas de capture. Quitter l'écran au milieu d'une étape la perd : on recommence.
 */
@HiltViewModel
class CalibrationViewModel
    @Inject
    constructor(
        private val observeSettings: ObserveSettings,
        private val runCalibration: RunCalibration,
        private val saveCalibration: SaveCalibration,
        private val holdTestMode: HoldTestMode,
    ) : ViewModel() {
        private val state = MutableStateFlow(CalibrationUiState())
        private val effects = Channel<CalibrationEffect>(Channel.BUFFERED)
        private var calibration: Job? = null
        private var testMode: Job? = null

        /** État de l'écran. */
        val uiState: StateFlow<CalibrationUiState> = state.asStateFlow()

        /** Effets ponctuels, lus une fois par l'écran. */
        val uiEffects: Flow<CalibrationEffect> = effects.receiveAsFlow()

        init {
            viewModelScope.launch {
                observeSettings().collect { settings -> state.update { it.copy(tapCount = settings.tapCount) } }
            }
        }

        /** Traite une action de l'utilisateur ou du cycle de vie. */
        fun onEvent(event: CalibrationEvent) {
            when (event) {
                CalibrationEvent.Start, CalibrationEvent.Restart -> start()
                CalibrationEvent.Save -> save()
                CalibrationEvent.Started -> holdTestMode()
                CalibrationEvent.Stopped -> stop()
            }
        }

        private fun holdTestMode() {
            if (testMode == null) testMode = viewModelScope.launch { holdTestMode.invoke() }
        }

        private fun stop() {
            testMode?.cancel()
            testMode = null
            val step = state.value.step
            val verified = step == CalibrationStep.VERIFY && state.value.verification?.isComplete == true
            if (step in RUNNING_STEPS && !verified) {
                calibration?.cancel()
                state.update { CalibrationUiState(tapCount = it.tapCount) }
            }
        }

        private fun start() {
            calibration?.cancel()
            calibration =
                viewModelScope.launch {
                    val settings = observeSettings().first()
                    state.update { CalibrationUiState(tapCount = settings.tapCount, step = CalibrationStep.STILL) }
                    val noiseFloor = measureNoise()
                    state.update { it.copy(step = CalibrationStep.GESTURES) }
                    when (val outcome = recordGestures(noiseFloor, settings.tapCount)) {
                        is CalibrationOutcome.Calibrated -> {
                            verify(outcome.result, settings.sensitivity)
                        }

                        is CalibrationOutcome.NotEnoughGestures -> {
                            state.update {
                                it.copy(
                                    step = CalibrationStep.FAILED,
                                    failure = outcome,
                                )
                            }
                        }
                    }
                }
        }

        private suspend fun measureNoise(): Float {
            var noiseFloor = 0f
            runCalibration.measureNoise().collect { measurement ->
                when (measurement) {
                    is NoiseMeasurement.Progress -> {
                        state.update { it.copy(stillProgress = measurement.elapsed / RunCalibration.STILL_DURATION) }
                    }

                    is NoiseMeasurement.Measured -> {
                        noiseFloor = measurement.noiseFloor
                    }
                }
            }
            return noiseFloor
        }

        private suspend fun recordGestures(
            noiseFloor: Float,
            tapCount: TapCount,
        ): CalibrationOutcome {
            var outcome: CalibrationOutcome? = null
            runCalibration.recordGestures(noiseFloor, tapCount).collect { recording ->
                when (recording) {
                    is GestureRecording.Progress -> {
                        state.update { it.copy(taps = recording.taps, gestures = recording.gestures) }
                    }

                    is GestureRecording.Recorded -> {
                        outcome = recording.outcome
                    }
                }
            }
            return checkNotNull(outcome) { "The recording ended without an outcome" }
        }

        private suspend fun verify(
            result: CalibrationResult,
            sensitivity: Sensitivity,
        ) {
            state.update { it.copy(step = CalibrationStep.VERIFY, result = result) }
            runCalibration.verify(result, sensitivity).collect { verification ->
                state.update { it.copy(verification = verification) }
            }
        }

        private fun save() {
            val result = state.value.result ?: return
            viewModelScope.launch {
                saveCalibration(result)
                effects.send(CalibrationEffect.Saved)
            }
        }

        private companion object {
            /** Étapes qui écoutent les capteurs. */
            val RUNNING_STEPS = setOf(CalibrationStep.STILL, CalibrationStep.GESTURES, CalibrationStep.VERIFY)
        }
    }

/** Étapes de l'écran de calibration. */
enum class CalibrationStep {
    /** Explications, avant de commencer. */
    INTRO,

    /** Téléphone immobile en main. */
    STILL,

    /** L'utilisateur fait le geste plusieurs fois. */
    GESTURES,

    /** Essais avec la nouvelle calibration, puis enregistrer ou recommencer. */
    VERIFY,

    /** Pas assez de gestes reconnus : recommencer. */
    FAILED,
}

/**
 * État de la calibration.
 *
 * @property step étape affichée.
 * @property tapCount nombre de taps du geste calibré.
 * @property stillProgress avancement de l'étape immobile, de 0 à 1.
 * @property taps taps détectés pendant l'étape des gestes.
 * @property gestures gestes commencés pendant l'étape des gestes.
 * @property result calibration calculée, à vérifier puis enregistrer.
 * @property verification essais de la vérification.
 * @property failure raison de l'échec de l'étape des gestes.
 */
data class CalibrationUiState(
    val step: CalibrationStep = CalibrationStep.INTRO,
    val tapCount: TapCount = TapCount.DEFAULT,
    val stillProgress: Double = 0.0,
    val taps: Int = 0,
    val gestures: Int = 0,
    val result: CalibrationResult? = null,
    val verification: Verification? = null,
    val failure: CalibrationOutcome.NotEnoughGestures? = null,
) {
    /** Gestes demandés pendant l'étape des gestes. */
    val requiredGestures: Int
        get() = CalibrationCalculator.CALIBRATION_GESTURES
}

/** Actions sur la calibration. */
sealed interface CalibrationEvent {
    /** Commencer la calibration. */
    data object Start : CalibrationEvent

    /** Tout recommencer, depuis l'étape immobile. */
    data object Restart : CalibrationEvent

    /** Enregistrer la calibration vérifiée. */
    data object Save : CalibrationEvent

    /** L'écran passe au premier plan : le service passe en mode test. */
    data object Started : CalibrationEvent

    /** L'écran quitte le premier plan : le service reprend, l'étape en cours est perdue. */
    data object Stopped : CalibrationEvent
}

/** Effets ponctuels de la calibration. */
sealed interface CalibrationEffect {
    /** La calibration est enregistrée : retour à l'écran précédent. */
    data object Saved : CalibrationEffect
}
