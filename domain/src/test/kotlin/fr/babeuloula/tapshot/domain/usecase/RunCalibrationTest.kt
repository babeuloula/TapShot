package fr.babeuloula.tapshot.domain.usecase

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FixedClock
import fr.babeuloula.tapshot.domain.fixtures.aCalibrationSession
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.fixtures.aTap
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.model.CalibrationOutcome
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GestureRecording
import fr.babeuloula.tapshot.domain.model.NoiseMeasurement
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.Verification
import fr.babeuloula.tapshot.domain.service.CalibrationCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Les trois étapes de la calibration sur capteurs simulés (SPEC §3.4). */
@OptIn(ExperimentalCoroutinesApi::class)
class RunCalibrationTest {
    private val sensors = FakeSensorStream()
    private val calculator = CalibrationCalculator(FixedClock(Instant.parse("2026-12-04T10:00:00Z")))

    @Test
    fun `measures the noise over three seconds of a still phone, then stops listening`() =
        runTest {
            val still = stillNoise(4.seconds).samples()

            calibration().measureNoise().test {
                assertEquals(NoiseMeasurement.Progress(0.seconds), awaitItem())
                sensors.send(still)

                val events = awaitUntil { it is NoiseMeasurement.Measured }
                val progress = events.filterIsInstance<NoiseMeasurement.Progress>().map { it.elapsed }
                assertEquals(progress.sorted(), progress)
                assertTrue(progress.last() < RunCalibration.STILL_DURATION)
                val threeSeconds = still.takeWhile { it.timestampNanos <= 3_000_000_000L }
                assertEquals(
                    calculator.noiseFloor(threeSeconds),
                    (events.last() as NoiseMeasurement.Measured).noiseFloor,
                )
                awaitComplete()
            }
            assertFalse(sensors.isListening)
        }

    @Test
    fun `counts taps and gestures live, and calibrates once the fifth gesture is over`() =
        runTest {
            calibration().recordGestures(NOISE, TapCount.TWO).test {
                assertEquals(GestureRecording.Progress(0, 0), awaitItem())
                sensors.send(aCalibrationSession(taps = 2).samples())

                val events = awaitUntil { it is GestureRecording.Recorded }
                val progress = events.filterIsInstance<GestureRecording.Progress>()
                assertEquals((1..10).toList(), progress.map { it.taps })
                assertEquals(listOf(1, 1, 2, 2, 3, 3, 4, 4, 5, 5), progress.map { it.gestures })
                val outcome = (events.last() as GestureRecording.Recorded).outcome
                assertEquals(TapCount.TWO, (outcome as CalibrationOutcome.Calibrated).result.tapCount)
                awaitComplete()
            }
            assertFalse(sensors.isListening)
        }

    @Test
    fun `waits for the end of the last gesture before calibrating`() =
        runTest {
            val session = aCalibrationSession(taps = 3).samples()
            // Gestes à 1 s, 3,5 s, 6 s, 8,5 s et 11 s : coupé juste après le 3e tap du dernier (11,5 s).
            val cut = session.takeWhile { it.timestampNanos < 11_600_000_000L }

            calibration().recordGestures(NOISE, TapCount.THREE).test {
                awaitItem()
                sensors.send(cut)

                assertEquals(
                    GestureRecording.Progress(15, 5),
                    awaitUntil { it == GestureRecording.Progress(15, 5) }.last(),
                )
                expectNoEvents()
                assertTrue(sensors.isListening)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `gives up after the recording timeout and reports the missing gestures`() =
        runTest {
            calibration().recordGestures(NOISE, TapCount.TWO).test {
                awaitItem()
                sensors.send((stillNoise(31.seconds) + aTap(at = 5.seconds)).samples())

                val recorded = awaitUntil { it is GestureRecording.Recorded }.last() as GestureRecording.Recorded
                assertEquals(
                    CalibrationOutcome.NotEnoughGestures(0, CalibrationCalculator.MIN_GESTURES),
                    recorded.outcome,
                )
                awaitComplete()
            }
        }

    @Test
    fun `verifies the calibration over three attempts, a lone tap being a failed one`() =
        runTest {
            calibration().verify(aCalibration(), Sensitivity.DEFAULT).test {
                assertEquals(Verification(0, 0, 3), awaitItem())

                sensors.send(aGesture(count = 2).samples())
                assertEquals(Verification(1, 1, 3), awaitItem())
                sensors.send((stillNoise(3.seconds) + aTap(at = 1.seconds)).samples(originNanos = 10_000_000_000L))
                assertEquals(Verification(2, 1, 3), awaitItem())
                sensors.send(aGesture(count = 2, gap = 300.milliseconds).samples(originNanos = 20_000_000_000L))
                val last = awaitItem()

                assertEquals(Verification(3, 2, 3), last)
                assertTrue(last.isComplete)
                awaitComplete()
            }
            assertFalse(sensors.isListening)
        }

    private fun TestScope.calibration() = RunCalibration(sensors, calculator, UnconfinedTestDispatcher(testScheduler))

    private fun aCalibration(): CalibrationResult {
        val outcome =
            calculator.calculate(
                stillNoise(3.seconds).samples(),
                aCalibrationSession(taps = 2).samples(),
                TapCount.TWO,
            )
        return (outcome as CalibrationOutcome.Calibrated).result
    }

    /** Lit les éléments jusqu'au premier qui remplit [last], inclus. */
    private suspend fun <T> ReceiveTurbine<T>.awaitUntil(last: (T) -> Boolean): List<T> {
        val items = mutableListOf<T>()
        do {
            items += awaitItem()
        } while (!last(items.last()))
        return items
    }

    private companion object {
        /** Bruit de fond d'un téléphone tenu en main, en m/s². */
        const val NOISE = 0.087f
    }
}
