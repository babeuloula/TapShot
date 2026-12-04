package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.model.GestureEvent.GestureDetected
import fr.babeuloula.tapshot.domain.model.GestureEvent.SequenceProgress
import fr.babeuloula.tapshot.domain.model.GestureEvent.TapCandidate
import fr.babeuloula.tapshot.domain.model.TapCount
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

/** Séquence de N taps (SPEC §3.3), pour N = 2 et N = 3, sur des taps candidats datés à la main. */
class TapSequenceRecognizerTest {
    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `recognizes N evenly spaced taps at once, the last one`(tapCount: TapCount) {
        val events = recognize(tapCount, tapsAt(tapCount.taps, gapMs = 250))

        assertEquals(listOf(lastTapAt(tapCount, 250)), events.detections())
    }

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `reports the progress of the sequence tap after tap`(tapCount: TapCount) {
        val events = recognize(tapCount, tapsAt(tapCount.taps, gapMs = 250))

        assertEquals((1..tapCount.taps).toList(), events.filterIsInstance<SequenceProgress>().map { it.count })
        assertEquals(tapCount.taps, events.filterIsInstance<TapCandidate>().size)
    }

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `a sequence too slow is never recognized`(tapCount: TapCount) {
        val events = recognize(tapCount, tapsAt(tapCount.taps, gapMs = 500))

        assertEquals(emptyList<Long>(), events.detections())
        assertEquals(List(tapCount.taps) { 1 }, events.filterIsInstance<SequenceProgress>().map { it.count })
    }

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `a tap too fast is ignored, the next one in time completes the sequence`(tapCount: TapCount) {
        val taps = tapsAt(tapCount.taps - 1, gapMs = 250)
        val last = taps.last().peakNanos
        val tooFast = tap(atMs = toMs(last) + 90)
        val inTime = tap(atMs = toMs(last) + 250)

        val events = recognize(tapCount, taps + tooFast + inTime)

        assertEquals(listOf(inTime.peakNanos), events.detections())
        assertEquals(tapCount.taps, events.filterIsInstance<TapCandidate>().size)
    }

    @Test
    fun `a slow tap starts a new sequence that can still succeed`() {
        val taps = listOf(tap(1000), tap(1600), tap(1850), tap(2100))

        val events = recognize(TapCount.THREE, taps)

        assertEquals(listOf(ms(2100)), events.detections())
        assertEquals(listOf(1, 1, 2, 3), events.filterIsInstance<SequenceProgress>().map { it.count })
    }

    @Test
    fun `a triple tap in two taps mode triggers only once`() {
        val events = recognize(TapCount.TWO, tapsAt(3, gapMs = 250))

        assertEquals(listOf(ms(1250)), events.detections())
    }

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `nothing is detected during the cooldown, even a whole new sequence`(tapCount: TapCount) {
        val first = tapsAt(tapCount.taps, gapMs = 200)
        val duringCooldown = tapsAt(tapCount.taps, gapMs = 200, firstMs = toMs(first.last().peakNanos) + 300)

        val events = recognize(tapCount, first + duringCooldown)

        assertEquals(1, events.detections().size)
        assertEquals(tapCount.taps, events.filterIsInstance<TapCandidate>().size)
    }

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `a sequence works again once the cooldown is over`(tapCount: TapCount) {
        val first = tapsAt(tapCount.taps, gapMs = 200)
        val afterCooldown = tapsAt(tapCount.taps, gapMs = 200, firstMs = toMs(first.last().peakNanos) + 1600)

        assertEquals(2, recognize(tapCount, first + afterCooldown).detections().size)
    }

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `a sequence that starts while the phone moves is not opened`(tapCount: TapCount) {
        val moving =
            tapsAt(tapCount.taps, gapMs = 250).mapIndexed { i, tap ->
                if (i ==
                    0
                ) {
                    tap.copy(precedingEnergy = 2f)
                } else {
                    tap
                }
            }

        val events = recognize(tapCount, moving)

        assertEquals(emptyList<Long>(), events.detections())
        assertEquals(tapCount.taps, events.filterIsInstance<TapCandidate>().size)
    }

    @Test
    fun `only the first tap needs calm before it`() {
        val taps = tapsAt(3, gapMs = 250).mapIndexed { i, tap -> if (i > 0) tap.copy(precedingEnergy = 2f) else tap }

        assertEquals(1, recognize(TapCount.THREE, taps).detections().size)
    }

    @Test
    fun `the calm limit follows the calibrated noise floor`() {
        val tap = tap(1000).copy(precedingEnergy = 0.5f)

        assertEquals(
            1,
            recognize(
                TapCount.TWO,
                listOf(tap),
                DetectionConfig(noiseFloor = 0.2f),
            ).filterIsInstance<SequenceProgress>().size,
        )
        assertEquals(
            0,
            recognize(
                TapCount.TWO,
                listOf(tap),
                DetectionConfig(noiseFloor = 0.1f),
            ).filterIsInstance<SequenceProgress>().size,
        )
    }

    @Test
    fun `abandons a sequence whose next tap does not come in time, once its confirmation delay is over`() {
        val recognizer = TapSequenceRecognizer(DetectionConfig(tapCount = TapCount.THREE))
        recognizer.onTap(tap(1000))

        // maxGap (450 ms) plus deux fois maxFall (40 ms) : délai de confirmation d'un tap arrivé à temps.
        assertNull(recognizer.onTime(ms(1530)))
        assertEquals(SequenceProgress(ms(1531), 0, TapCount.THREE), recognizer.onTime(ms(1531)))
        assertNull(recognizer.onTime(ms(2000)))
    }

    @Test
    fun `a tap that peaked in time still counts when it is confirmed after max gap`() {
        val recognizer = TapSequenceRecognizer(DetectionConfig(tapCount = TapCount.TWO))
        recognizer.onTap(tap(1000))
        recognizer.onTime(ms(1460))

        val events = recognizer.onTap(tap(1445))

        assertEquals(listOf(ms(1445)), events.detections())
    }

    @Test
    fun `follows a calibrated max gap`() {
        val config = DetectionConfig(tapCount = TapCount.TWO, maxGap = DetectionConfig.MAX_GAP_RANGE.endInclusive)

        assertEquals(1, recognize(TapCount.TWO, tapsAt(2, gapMs = 650), config).detections().size)
    }

    @Test
    fun `forgets the sequence and the cooldown after a reset`() {
        val recognizer = TapSequenceRecognizer(DetectionConfig(tapCount = TapCount.TWO))
        tapsAt(2, gapMs = 200).forEach(recognizer::onTap)
        recognizer.reset()

        val events = tapsAt(2, gapMs = 200, firstMs = 1500).flatMap(recognizer::onTap)

        assertEquals(1, events.detections().size)
    }

    private fun recognize(
        tapCount: TapCount,
        taps: List<DetectedTap>,
        config: DetectionConfig = DetectionConfig(),
    ): List<GestureEvent> {
        val recognizer = TapSequenceRecognizer(config.copy(tapCount = tapCount))
        return taps.flatMap { recognizer.onTap(it) }
    }

    private fun List<GestureEvent>.detections() = filterIsInstance<GestureDetected>().map { it.timestampNanos }

    private fun tapsAt(
        count: Int,
        gapMs: Long,
        firstMs: Long = 1000,
    ) = (0 until count).map { tap(firstMs + it * gapMs) }

    private fun lastTapAt(
        tapCount: TapCount,
        gapMs: Long,
    ) = ms(1000 + (tapCount.taps - 1) * gapMs)

    private fun tap(atMs: Long) =
        DetectedTap(startNanos = ms(atMs) - 5_000_000L, peakNanos = ms(atMs), amplitude = 6f, precedingEnergy = 0.1f)

    private fun ms(value: Long) = value * 1_000_000L

    private fun toMs(nanos: Long) = nanos / 1_000_000L
}
