package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTrace
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTraceCsv
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceScenario
import fr.babeuloula.tapshot.domain.model.TapCount
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.StringReader
import java.io.StringWriter
import kotlin.time.Duration.Companion.seconds

/** Format CSV des traces (SPEC §10) : écriture, relecture à l'identique, erreurs explicites. */
class SensorTraceCsvTest {
    private val trace =
        SensorTrace(
            scenario = TraceScenario.THREE_TAPS,
            tapCount = TapCount.THREE,
            expectedGestures = 1,
            device = "Google Pixel 8 (Android 37)",
            samples = (aGesture(count = 3) + stillNoise(1.seconds)).samples() + aProximitySample(9L, near = true),
        )

    @Test
    fun `reads back exactly what it wrote`() {
        assertEquals(trace, SensorTraceCsv.read(StringReader(write(trace))))
    }

    @Test
    fun `starts with the labelled header, then the columns`() {
        val lines = write(trace).lines()

        assertEquals(
            listOf(
                "# scenario=THREE_TAPS",
                "# tap_count=THREE",
                "# expected_gestures=1",
                "# device=Google Pixel 8 (Android 37)",
                "type,timestamp_ns,x,y,z",
            ),
            lines.take(5),
        )
        assertTrue(lines[5].startsWith("ACCELEROMETER,0,"), lines[5])
    }

    @Test
    fun `keeps the device on a single header line`() {
        val text = write(trace.copy(device = "Brand\nModel"))

        assertTrue("# device=Brand Model" in text.lines(), text)
    }

    @Test
    fun `names the faulty line`() {
        val broken = write(trace).lines().take(6).joinToString("\n") + "\nGYROSCOPE,12,oops,0,0\n"

        val error = assertThrows<IllegalArgumentException> { SensorTraceCsv.read(StringReader(broken)) }

        assertTrue("GYROSCOPE,12,oops,0,0" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `refuses a trace without its labels`() {
        val error =
            assertThrows<IllegalArgumentException> { SensorTraceCsv.read(StringReader("type,timestamp_ns,x,y,z\n")) }

        assertTrue("scenario" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `proposes gestures only for the gesture scenarios`() {
        assertEquals(
            setOf(TraceScenario.TWO_TAPS, TraceScenario.THREE_TAPS),
            TraceScenario.entries.filter { it.gesturesByDefault > 0 }.toSet(),
        )
    }

    private fun write(trace: SensorTrace) = StringWriter().also { SensorTraceCsv.write(trace, it) }.toString()
}
