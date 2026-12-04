package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.fixtures.FakeGestureGate
import fr.babeuloula.tapshot.domain.fixtures.Gravity
import fr.babeuloula.tapshot.domain.fixtures.Signal
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.fixtures.aTap
import fr.babeuloula.tapshot.domain.fixtures.screenTyping
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.fixtures.walking
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.gate.GestureGate
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.model.GestureEvent.GestureBlocked
import fr.babeuloula.tapshot.domain.model.GestureEvent.GestureDetected
import fr.babeuloula.tapshot.domain.model.GestureEvent.SequenceProgress
import fr.babeuloula.tapshot.domain.model.GestureEvent.TapCandidate
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.TapCount
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Toute la chaîne, des échantillons aux événements (SPEC §3.1), sur signaux synthétiques. */
class GesturePipelineTest {
    private val deviceState = FakeDeviceStateProvider()

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `turns N taps on the back into a recognized gesture`(tapCount: TapCount) =
        runTest {
            val events = run(aGesture(count = tapCount.taps), DetectionConfig(tapCount = tapCount))

            assertEquals(tapCount.taps, events.filterIsInstance<TapCandidate>().size)
            assertEquals((1..tapCount.taps).toList(), events.filterIsInstance<SequenceProgress>().map { it.count })
            assertEquals(1, events.filterIsInstance<GestureDetected>().size)
            assertTrue(events.last() is GestureDetected)
        }

    @Test
    fun `recognizes a gesture whose taps come almost at the max gap`() =
        runTest {
            val events = run(aGesture(count = 3, gap = 440.milliseconds), DetectionConfig(tapCount = TapCount.THREE))

            assertEquals(1, events.filterIsInstance<GestureDetected>().size)
        }

    /**
     * Un geste moyen (pic filtré ≈ 3,1 m/s²) contre le seuil par défaut (3 m/s²) multiplié par chaque cran :
     * 4,2 / 3,6 / 3 / 2,55 / 2,1 (ADR 0008). Il passe à partir du cran du milieu.
     */
    @ParameterizedTest
    @ValueSource(ints = [0, 1, 2, 3, 4])
    fun `each sensitivity step moves the threshold`(step: Int) =
        runTest {
            val config = DetectionConfig(tapCount = TapCount.TWO, sensitivity = Sensitivity(step))

            val detected = run(aGesture(count = 2, amplitude = 3.3f), config).filterIsInstance<GestureDetected>()

            assertEquals(if (step >= Sensitivity.DEFAULT.step) 1 else 0, detected.size)
        }

    @Test
    fun `walking, typing and a single tap trigger nothing`() =
        runTest {
            val config = DetectionConfig(tapCount = TapCount.TWO)

            assertEquals(emptyList<GestureEvent>(), run(walking(5.seconds), config))
            assertEquals(emptyList<GestureEvent>(), run(screenTyping(5.seconds), config))
            assertEquals(
                0,
                run(stillNoise(2.seconds) + aTap(at = 1.seconds), config).filterIsInstance<GestureDetected>().size,
            )
        }

    @Test
    fun `reports a sequence left without its next tap`() =
        runTest {
            val events = run(stillNoise(3.seconds) + aTap(at = 1.seconds), DetectionConfig(tapCount = TapCount.THREE))

            assertEquals(listOf(1, 0), events.filterIsInstance<SequenceProgress>().map { it.count })
        }

    @Test
    fun `a blocking gate turns the gesture into a blocked one`() =
        runTest {
            val gates = setOf(FakeGestureGate(GateId.IN_CALL), FakeGestureGate(GateId.POCKET, blocking = true))

            val events = run(aGesture(count = 2), DetectionConfig(tapCount = TapCount.TWO), gates)

            assertEquals(0, events.filterIsInstance<GestureDetected>().size)
            assertEquals(listOf(GateId.POCKET), events.filterIsInstance<GestureBlocked>().map { it.gate })
        }

    @Test
    fun `disabled gates block nothing, even when their situation is met`() =
        runTest {
            val gates = GateId.entries.map { FakeGestureGate(it, blocking = true) }.toSet()
            val pipeline =
                GesturePipeline(DetectionConfig(tapCount = TapCount.TWO), emptySet(), GateKeeper(gates, deviceState))

            val events = pipeline.events(aGesture(count = 2).samples().asFlow()).toList()

            assertEquals(1, events.filterIsInstance<GestureDetected>().size)
            assertTrue(gates.all { it.contexts.isEmpty() })
        }

    @Test
    fun `gates are evaluated only when the gesture is recognized`() =
        runTest {
            val gate = FakeGestureGate(GateId.IN_CALL)

            val events = run(aGesture(count = 2), DetectionConfig(tapCount = TapCount.TWO), setOf(gate))

            assertEquals(1, events.filterIsInstance<GestureDetected>().size)
            assertEquals(1, gate.contexts.size)
            assertEquals(1, deviceState.reads)
        }

    @Test
    fun `gates see whether the phone lies flat at the moment of the gesture`() =
        runTest {
            val gate = FakeGestureGate(GateId.FLAT)
            val onTable =
                aGesture(count = 2, firstAt = 1.5.seconds) +
                    stillNoise(3.seconds, noise = 0.02f, rotationNoise = 0.002f)
            val pipeline =
                GesturePipeline(
                    DetectionConfig(tapCount = TapCount.TWO),
                    setOf(GateId.FLAT),
                    GateKeeper(setOf(gate), deviceState),
                )

            pipeline.events(onTable.samples(gravity = Gravity.FLAT).asFlow()).toList()

            assertTrue(
                gate.contexts
                    .single()
                    .posture.isLyingFlat,
            )
        }

    @Test
    fun `starts afresh at each collection`() =
        runTest {
            val pipeline =
                GesturePipeline(
                    DetectionConfig(tapCount = TapCount.TWO),
                    emptySet(),
                    GateKeeper(emptySet(), deviceState),
                )
            val samples = aGesture(count = 2).samples()

            val first = pipeline.events(samples.asFlow()).toList()
            val second = pipeline.events(samples.asFlow()).toList()

            assertEquals(first, second)
        }

    private suspend fun run(
        signal: Signal,
        config: DetectionConfig,
        gates: Set<GestureGate> = emptySet(),
    ): List<GestureEvent> =
        GesturePipeline(config, gates.map { it.id }.toSet(), GateKeeper(gates, deviceState))
            .events(signal.samples().asFlow())
            .toList()
}
