package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.model.GestureRecording
import fr.babeuloula.tapshot.domain.model.NoiseMeasurement
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.Verification
import fr.babeuloula.tapshot.domain.port.SensorStream
import fr.babeuloula.tapshot.domain.service.CalibrationCalculator
import fr.babeuloula.tapshot.domain.service.GesturePipeline
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transformWhile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Les trois étapes de la calibration (SPEC §3.4), chacune un flux qui écoute les capteurs le temps
 * de sa collecte et se termine seul. Les durées se mesurent sur les horodatages des capteurs.
 *
 * @param detectionDispatcher où tournent l'écoute et les calculs.
 */
class RunCalibration(
    private val sensorStream: SensorStream,
    private val calculator: CalibrationCalculator,
    private val detectionDispatcher: CoroutineDispatcher,
) {
    /** Étape 1 : [STILL_DURATION] de téléphone immobile, puis le bruit de fond mesuré. */
    fun measureNoise(): Flow<NoiseMeasurement> =
        flow {
            val samples = mutableListOf<SensorSample>()
            var startNanos: Long? = null
            var reported = Duration.ZERO
            emit(NoiseMeasurement.Progress(Duration.ZERO))
            emitAll(
                sensorStream.samples().transformWhile { sample ->
                    samples += sample
                    val start = startNanos ?: sample.timestampNanos.also { startNanos = it }
                    val elapsed = (sample.timestampNanos - start).nanoseconds
                    when {
                        elapsed >= STILL_DURATION -> {
                            emit(NoiseMeasurement.Measured(calculator.noiseFloor(samples)))
                        }

                        elapsed - reported >= PROGRESS_STEP -> {
                            reported = elapsed
                            emit(NoiseMeasurement.Progress(elapsed))
                        }
                    }
                    elapsed < STILL_DURATION
                },
            )
        }.flowOn(detectionDispatcher)

    /**
     * Étape 2 : l'utilisateur fait [CalibrationCalculator.CALIBRATION_GESTURES] fois le geste de
     * [tapCount] taps. Les taps et les gestes sont comptés en direct ; l'enregistrement s'arrête quand
     * le dernier geste est fini (aucun tap pendant [CalibrationCalculator.GESTURE_SPLIT]), ou au bout de
     * [RECORDING_TIMEOUT], puis la calibration est calculée.
     */
    fun recordGestures(
        noiseFloor: Float,
        tapCount: TapCount,
    ): Flow<GestureRecording> =
        flow {
            val samples = mutableListOf<SensorSample>()
            val detector = calculator.tapDetector(noiseFloor)
            val split = CalibrationCalculator.GESTURE_SPLIT.inWholeNanoseconds
            var startNanos: Long? = null
            var lastPeakNanos: Long? = null
            var taps = 0
            var gestures = 0
            emit(GestureRecording.Progress(taps = 0, gestures = 0))
            emitAll(
                sensorStream.samples().transformWhile { sample ->
                    samples += sample
                    val start = startNanos ?: sample.timestampNanos.also { startNanos = it }
                    detector.onSample(sample)?.let { tap ->
                        val previous = lastPeakNanos
                        if (previous == null || tap.peakNanos - previous > split) gestures++
                        taps++
                        lastPeakNanos = tap.peakNanos
                        emit(GestureRecording.Progress(taps, gestures))
                    }
                    val lastGestureOver =
                        gestures >= CalibrationCalculator.CALIBRATION_GESTURES &&
                            sample.timestampNanos - (lastPeakNanos ?: sample.timestampNanos) > split
                    val timedOut = (sample.timestampNanos - start).nanoseconds >= RECORDING_TIMEOUT
                    val done = lastGestureOver || timedOut
                    if (done) emit(GestureRecording.Recorded(calculator.calculate(noiseFloor, samples, tapCount)))
                    !done
                },
            )
        }.flowOn(detectionDispatcher)

    /**
     * Étape 3 : [VERIFICATION_ATTEMPTS] essais du geste avec la configuration tirée de [calibration] et
     * de la [sensitivity] actuelle, sans garde-fou. Émet le décompte après chaque essai ; se termine
     * avec le dernier.
     */
    fun verify(
        calibration: CalibrationResult,
        sensitivity: Sensitivity,
    ): Flow<Verification> =
        flow {
            val config = DetectionConfig.from(calibration.tapCount, sensitivity, calibration)
            val pipeline = GesturePipeline(config, emptySet(), GateKeeper(emptySet()) { NO_DEVICE_STATE })
            var verification = Verification(attempts = 0, successes = 0, required = VERIFICATION_ATTEMPTS)
            var inSequence = false
            emit(verification)
            emitAll(
                pipeline.events(sensorStream.samples()).transformWhile { event ->
                    val attemptEnded =
                        when (event) {
                            is GestureEvent.GestureDetected -> {
                                verification = verification.succeeded()
                                inSequence = false
                                true
                            }

                            is GestureEvent.SequenceProgress -> {
                                val abandoned = event.count == 0 && inSequence
                                if (abandoned) verification = verification.failed()
                                inSequence = event.count > 0
                                abandoned
                            }

                            else -> {
                                false
                            }
                        }
                    if (attemptEnded) emit(verification)
                    !verification.isComplete
                },
            )
        }.flowOn(detectionDispatcher)

    private fun Verification.succeeded() = copy(attempts = attempts + 1, successes = successes + 1)

    private fun Verification.failed() = copy(attempts = attempts + 1)

    /** Durées et nombres des étapes (SPEC §3.4). */
    companion object {
        /** Durée de l'étape du téléphone immobile. */
        val STILL_DURATION: Duration = 3.seconds

        /** Durée maximale de l'étape des gestes. */
        val RECORDING_TIMEOUT: Duration = 30.seconds

        /** Essais de la vérification. */
        const val VERIFICATION_ATTEMPTS: Int = 3

        /** Pas de la progression de l'étape immobile. */
        private val PROGRESS_STEP = 100.milliseconds

        /** La vérification ignore les garde-fous : l'état du téléphone n'y compte pas. */
        private val NO_DEVICE_STATE = DeviceState(isInCall = false, isLocked = false)
    }
}
