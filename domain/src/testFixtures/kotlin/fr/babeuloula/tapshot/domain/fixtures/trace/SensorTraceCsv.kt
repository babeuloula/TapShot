package fr.babeuloula.tapshot.domain.fixtures.trace

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.model.TapCount
import java.io.Reader
import java.io.Writer

/**
 * Format CSV des traces (SPEC §10) : un en-tête de commentaires `# clé=valeur` (scénario, nombre de
 * taps, gestes attendus, appareil), puis la ligne `type,timestamp_ns,x,y,z` et un échantillon par
 * ligne. Les nombres s'écrivent au format de Kotlin, indépendant de la langue du téléphone.
 *
 * ```
 * # scenario=THREE_TAPS
 * # tap_count=THREE
 * # expected_gestures=5
 * # device=Google Pixel 8 (Android 37)
 * type,timestamp_ns,x,y,z
 * ACCELEROMETER,123456789,0.12,6.94,6.95
 * ```
 */
object SensorTraceCsv {
    /** Ligne de titre des colonnes. */
    const val COLUMNS: String = "type,timestamp_ns,x,y,z"

    private const val SCENARIO = "scenario"
    private const val TAP_COUNT = "tap_count"
    private const val EXPECTED = "expected_gestures"
    private const val DEVICE = "device"
    private const val COLUMN_COUNT = 5

    /** Écrit [trace] dans [writer], sans le fermer. */
    fun write(
        trace: SensorTrace,
        writer: Writer,
    ) {
        writer.appendLine("# $SCENARIO=${trace.scenario.name}")
        writer.appendLine("# $TAP_COUNT=${trace.tapCount.name}")
        writer.appendLine("# $EXPECTED=${trace.expectedGestures}")
        writer.appendLine("# $DEVICE=${trace.device.replace('\n', ' ')}")
        writer.appendLine(COLUMNS)
        trace.samples.forEach { writer.appendLine("${it.type.name},${it.timestampNanos},${it.x},${it.y},${it.z}") }
    }

    /** Relit une trace écrite par [write] ; une ligne illisible lève une [IllegalArgumentException] qui la cite. */
    fun read(reader: Reader): SensorTrace {
        val header = mutableMapOf<String, String>()
        val samples = mutableListOf<SensorSample>()
        reader.useLines { lines ->
            lines.filter { it.isNotBlank() && it != COLUMNS }.forEachIndexed { index, line ->
                if (line.startsWith("#")) {
                    line
                        .removePrefix("#")
                        .trim()
                        .split("=", limit = 2)
                        .let { header[it[0]] = it.getOrElse(1) { "" } }
                } else {
                    samples += parseSample(line, index)
                }
            }
        }
        return SensorTrace(
            scenario = TraceScenario.valueOf(header.required(SCENARIO)),
            tapCount = TapCount.valueOf(header.required(TAP_COUNT)),
            expectedGestures = header.required(EXPECTED).toInt(),
            device = header[DEVICE].orEmpty(),
            samples = samples,
        )
    }

    private fun parseSample(
        line: String,
        index: Int,
    ): SensorSample {
        val cells = line.split(",")
        require(
            cells.size == COLUMN_COUNT,
        ) { "Line ${index + 1} has ${cells.size} columns instead of $COLUMN_COUNT: $line" }
        return runCatching {
            SensorSample(
                SensorType.valueOf(cells[0]),
                cells[1].toLong(),
                cells[2].toFloat(),
                cells[3].toFloat(),
                cells[4].toFloat(),
            )
        }.getOrElse { throw IllegalArgumentException("Line ${index + 1} cannot be read: $line", it) }
    }

    private fun Map<String, String>.required(key: String): String =
        requireNotNull(this[key]) { "Trace header is missing '$key'" }
}
